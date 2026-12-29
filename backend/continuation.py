"""Continue approved text work without taking the local action reservation."""

from main import log

READY = """
from continuations w
join items i on i.id=w.item_id and i.version=w.version
join deliveries d on d.item_id=i.id
join versions v on v.item_id=i.id and v.version=i.version
join decisions a on a.item_id=i.id and a.version=i.version
join devices dev on dev.id=a.device_id
where d.kind in ('approval','publication') and i.status='approved'
and a.payload->>'decision'='approve' and a.payload->>'digest'=v.digest
and (d.kind='approval' or a.payload->>'public_consent'='true')
and not dev.revoked and d.reserved_at is null and w.notified_at is null
and d.starts<=now() and d.expires>now()
and not (select paused from config where id=1)
"""


def claim(c):
    row = c.execute(
        """select i.id,i.version,i.title,i.category,i.subcategory,v.content """
        + READY
        + """ and w.started_at is null order by i.updated_at limit 1
        for update of i,w skip locked"""
    ).fetchone()
    if row:
        c.execute(
            "update continuations set started_at=now() where item_id=%s and version=%s",
            (row["id"], row["version"]),
        )
        row["kind"] = "continuation"
        row["messages"] = []
        row["content"] = {k: row["content"][k] for k in ("action", "body", "target")}
        log(c, "continuation_started", row["id"], row["version"])
    return row


def finish(c, item, version, result):
    row = c.execute(
        "select i.id "
        + READY
        + """ and i.id=%s and i.version=%s
        and w.started_at is not null and w.finished_at is null for update of i,w""",
        (item, version),
    ).fetchone()
    if not row:
        return
    output = (
        result.get("body")
        or "O servidor não pôde preparar esta etapa. Aguardando o chat original."
    )
    c.execute(
        "update continuations set finished_at=now(),output=%s where item_id=%s and version=%s",
        (output, item, version),
    )
    c.execute(
        "insert into messages(item_id,author,body) values(%s,'Codex',%s)",
        (item, "Etapa do servidor · Sem execução externa\n" + output),
    )
    if result.get("tokens") is not None:
        c.execute(
            "insert into usage(model,project,tokens) values('Codex','Aprovações',%s)",
            (result["tokens"],),
        )
    log(c, "continuation_ready", item, version)


def ready(c, data):
    row = c.execute(
        "select i.id,i.version,v.digest "
        + READY
        + """
       and d.ref=%s and v.digest=%s and
       (w.finished_at is not null or w.started_at < now()-interval '6 minutes'
        or (w.started_at is null and i.updated_at<now()-interval '8 minutes'))
       for update of i,w""",
        (data["ref"], data["digest"]),
    ).fetchone()
    if not row:
        state = c.execute(
            """select i.status,v.digest,w.notified_at from deliveries d
            join items i on i.id=d.item_id join versions v on v.item_id=i.id and v.version=i.version
            left join continuations w on w.item_id=i.id and w.version=i.version where d.ref=%s""",
            (data["ref"],),
        ).fetchone()
        return {
            "ready": False,
            "closed": bool(
                state
                and (
                    state["digest"] != data["digest"]
                    or state["notified_at"]
                    or state["status"] not in ("pending", "approved")
                )
            ),
        }
    if data["op"] == "wake":
        c.execute(
            "update continuations set notified_at=now() where item_id=%s and version=%s",
            (row["id"], row["version"]),
        )
        log(c, "resume_requested", row["id"], row["version"])
    return {"ready": True, "digest": row["digest"]}
