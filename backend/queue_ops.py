"""Private queue interface for the host worker. Never exposed over HTTP."""

import json
import sys
from uuid import UUID

from main import Proposal, db, log, propose


def claim(c):
    from delivery import expire

    expire(c)
    if c.execute("select paused from config for share").fetchone()["paused"]:
        return
    row = c.execute(
        """select j.id,j.item_id,j.kind,i.version,i.title,i.category,i.subcategory,v.content
        from jobs j join items i on i.id=j.item_id and i.version=j.version
        join versions v on v.item_id=i.id and v.version=i.version
        where j.status='queued' and j.kind in ('request','revise') and i.model='Codex'
        and i.status in ('request','changes') and v.content->>'action' in ('chat','publish','plan')
        and v.content->'media'='[]'::jsonb
        order by i.updated_at limit 1 for update of i,j skip locked"""
    ).fetchone()
    if row:
        row["messages"] = c.execute(
            "select body,author from messages where item_id=%s order by created_at desc limit 8",
            (row["item_id"],),
        ).fetchall()[::-1]
        c.execute("update jobs set status='running' where id=%s", (row["id"],))
        log(c, "draft_started", row["item_id"], row["version"])
    if not row:
        import continuation

        return continuation.claim(c)
    return row


def finish(c, job_id, result):
    row = c.execute(
        """select j.id,j.item_id,i.version,i.category,i.subcategory,v.content
      from jobs j join items i on i.id=j.item_id and i.version=j.version
      join versions v on v.item_id=i.id and v.version=i.version
      where j.id=%s and j.status='running' and j.kind in ('request','revise')
      and i.model='Codex' and i.status in ('request','changes') for update of i,j""",
        (job_id,),
    ).fetchone()
    if not row:
        raise ValueError("Job inválido ou concluído")
    item = row["item_id"]
    if not result.get("body"):
        c.execute("update jobs set status='uncertain' where id=%s", (job_id,))
        c.execute(
            "update items set status='uncertain',updated_at=now() where id=%s", (item,)
        )
        log(c, "uncertain", item, row["version"])
        return
    if row["category"] == "Conversas":
        if row["version"] == 1:
            c.execute(
                "insert into messages(item_id,author,body) values(%s,'Você',%s)",
                (item, row["content"]["body"]),
            )
        c.execute(
            "insert into messages(item_id,author,body) values(%s,'Codex',%s)",
            (item, result["body"]),
        )
        c.execute("update jobs set status='done' where id=%s", (job_id,))
        c.execute(
            "update items set status='done',updated_at=now() where id=%s", (item,)
        )
        c.execute(
            "insert into usage(model,project,tokens) values('Codex',%s,%s)",
            (row["category"], result.get("tokens")),
        )
        log(c, "reply", item, row["version"])
        return
    editorial = row["category"] == "LinkedIn"
    content = row["content"]
    action = "publish" if editorial else "plan"
    target = (
        "LinkedIn · perfil pessoal · público"
        if editorial
        else (row["subcategory"] or row["category"])
    )
    if content["action"] != "chat":
        target = content["target"]
        action = content["action"]
    draft = Proposal(body=result["body"], action=action, target=target)
    propose(c, item, draft)
    c.execute(
        "insert into messages(item_id,author,body) values(%s,'Codex',%s)",
        (item, draft.body),
    )
    c.execute(
        "insert into usage(model,project,tokens) values('Codex',%s,%s)",
        (row["subcategory"] or row["category"], result.get("tokens")),
    )


if __name__ == "__main__":
    with db() as conn:
        if sys.argv[1] == "claim":
            job = claim(conn)
            conn.commit()
            print(json.dumps(job, default=str))
        elif sys.argv[1] == "continue":
            import continuation

            continuation.finish(
                conn, UUID(sys.argv[2]), int(sys.argv[3]), json.load(sys.stdin)
            )
        elif sys.argv[1] == "finish":
            finish(conn, UUID(sys.argv[2]), json.load(sys.stdin))
