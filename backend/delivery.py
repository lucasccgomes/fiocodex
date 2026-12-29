"""Private operator interface. No network publishing or user decisions here."""

import base64
import datetime as dt
import json
import re
import sys

from main import Item, Proposal, create, db, log, propose, store_image, verified_image

CHANNELS = {
    "approval": ("Aprovações", None, "review", None),
    "publication": ("Aprovações", None, "publish", None),
    "daily": ("LinkedIn", "Dia a Dia", "publish", "LinkedIn · Perfil pessoal público"),
    "project": ("LinkedIn", None, "publish", "LinkedIn · Perfil pessoal público"),
    "profile": ("LinkedIn", "Perfil", "plan", "Alterar seção Sobre do LinkedIn"),
    "reminder": ("Projetos", None, "plan", "Decisão de desenvolvimento"),
    "test": ("LinkedIn", "Dia a Dia", "publish", "TESTE · Sem publicação"),
}


def setup(c, project="Diário de projetos"):
    if not isinstance(project, str) or not 0 < len(project.strip()) <= 120:
        raise ValueError("Projeto inválido")
    c.execute(
        "insert into delivery_settings values(1,%s) on conflict(id) do update set project=excluded.project",
        (project,),
    )
    pairs = [("Conversas", "Codex")] + [
        v[:2] for v in CHANNELS.values() if v[0] != "Aprovações"
    ]
    for category, sub in pairs:
        for parent, name in [("", category), (category, sub or project)]:
            c.execute(
                "insert into categories(parent,name) values(%s,%s) on conflict do nothing",
                (parent, name),
            )
    log(c, "category")


def expire(c):
    for row in c.execute(
        """update items i set status='expired',updated_at=now()
        from deliveries d where d.item_id=i.id and (d.expires<=now() or (d.kind='daily' and i.status<>'approved' and d.starts<=now()))
        and d.reserved_at is null and i.status in ('pending','approved','changes')
        returning i.id,i.version"""
    ):
        c.execute(
            "update jobs set status='done' where item_id=%s and status='queued'",
            (row["id"],),
        )
        log(c, "expired", row["id"], row["version"])


def lookup(c, ref):
    return c.execute(
        """select i.id,i.version,i.status,i.title,i.subcategory,v.content,v.digest,
        d.kind,d.starts,d.expires,d.reserved_at,d.result, a.payload, dev.revoked,
        d.starts<=now() and now()<d.expires as in_window
        from deliveries d join items i on i.id=d.item_id
        join versions v on v.item_id=i.id and v.version=i.version
        left join decisions a on a.item_id=i.id and a.version=i.version
        left join devices dev on a.device_id=dev.id
        where d.ref=%s for update of i,d""",
        (ref,),
    ).fetchone()


def send(c, ref, data, row):
    kind = data["kind"]
    cat, sub, action, target = CHANNELS[kind]
    if kind in ("approval", "publication"):
        sub = data["project"].strip()
        target = data["target"].strip()
        if not re.fullmatch(r"FC-[a-f0-9]{20}-[A-Za-z0-9_-]{1,55}", ref):
            raise ValueError("Referência de conversa inválida")
        if row and (sub != row["subcategory"] or data["title"] != row["title"]):
            raise ValueError("Outra solicitação")
        for parent, name in [("", cat), (cat, sub)]:
            c.execute(
                "insert into categories(parent,name) values(%s,%s) on conflict do nothing",
                (parent, name),
            )
    elif sub is None:
        sub = c.execute("select project from delivery_settings where id=1").fetchone()[
            "project"
        ]
    now = dt.datetime.now(dt.UTC)
    start = now
    end = now + dt.timedelta(hours=24 if kind in ("project", "test") else 24 * 31)
    retry = None
    if kind == "publication" and ref[24:].startswith("retry-"):
        from retry_window import window
        retry, start, end = window(c, ref, data, now)
    if kind == "daily":
        day, hour = ref.removeprefix("LI-").rsplit("-", 1)
        if hour not in ("09", "13", "19") or not ref.startswith("LI-"):
            raise ValueError("Horário inválido")
        start = dt.datetime.fromisoformat(day + "T" + hour + ":00:00-03:00")
        end = start + dt.timedelta(minutes=30)
        if now >= start or start.date() != now.astimezone(start.tzinfo).date():
            raise ValueError("Horário perdido")
    if row:
        if (
            row["status"] != "changes"
            or row["kind"] != kind
            or row["reserved_at"]
            or row["digest"] != data.get("previous")
            or row["expires"] <= now
        ):
            raise ValueError("Referência já usada ou versão inválida")
        i = row["id"]
        end = row["expires"]
    else:
        item = Item(
            category=cat,
            subcategory=sub,
            model="Codex",
            title=data["title"],
            body="Revisar a proposta desta versão.",
        )
        i = create(item, (c, None))["id"]
        c.execute(
            "insert into deliveries(ref,item_id,kind,starts,expires) values(%s,%s,%s,%s,%s)",
            (ref, i, kind, start, end),
        )
    images = data.get("images", [])
    if len(images) > 10 or (images and action not in ("publish", "review")):
        raise ValueError("Anexos inválidos")
    refs = [store_image(c, base64.b64decode(x, validate=True)) for x in images]
    if retry:
        if retry["content"]["media"] != refs:
            raise ValueError("Anexos divergentes")
        c.execute("insert into delivery_retries(original,replacement) values(%s,%s)",
                  (retry["item_id"], i))
    if action == "publish" and len(data["body"]) > 3000:
        raise ValueError("Texto longo")
    if kind == "daily":
        target += " · " + day + " " + hour + "h BRT"
    propose(c, i, Proposal(body=data["body"], target=target, action=action, media=refs))
    log(c, "delivery", i)


def run(c, data):
    op = data["op"]
    if op == "setup":
        setup(c, data.get("project", "Diário de projetos"))
        return {"ok": True}
    expire(c)
    if op == "thread":
        prefix = data["prefix"]
        if not re.fullmatch(r"FC-[a-f0-9]{20}-", prefix):
            raise ValueError("Origem inválida")
        return c.execute(
            """select substr(d.ref,25) as ref,i.title,i.status,i.version,v.digest,d.expires
            from deliveries d join items i on i.id=d.item_id
            join versions v on v.item_id=i.id and v.version=i.version
            where d.kind in ('approval','publication') and starts_with(d.ref,%s)
            and i.status in ('pending','changes','approved','uncertain')
            order by i.updated_at desc""",
            (prefix,),
        ).fetchall()
    if op == "list":
        return c.execute(
            """select d.ref,d.kind,i.status,i.version,d.expires,d.reserved_at
            from deliveries d join items i on i.id=d.item_id
            where d.kind=%s order by i.updated_at desc limit 60""",
            (data["kind"],),
        ).fetchall()
    ref = data["ref"]
    if not re.fullmatch(r"[a-zA-Z0-9._-]{1,100}", ref):
        raise ValueError("Referência inválida")
    if op in ("ready", "wake"):
        import continuation

        return continuation.ready(c, data)
    r = lookup(c, ref)
    if op == "send":
        send(c, ref, data, r)
        r = lookup(c, ref)
    if not r:
        return {"status": "missing"}
    result = {
        key: r[key]
        for key in (
            "kind",
            "status",
            "title",
            "version",
            "digest",
            "starts",
            "expires",
            "reserved_at",
            "result",
        )
    }
    if op in ("status", "send"):
        result["comments"] = c.execute(
            """select body from messages where item_id=%s and author='Você'
                    order by created_at desc limit 5""",
            (r["id"],),
        ).fetchall()
        return result
    if op == "remove-test" and r["kind"] == "test" and r["status"] == "pending":
        i = r["id"]
        c.execute("delete from deliveries where item_id=%s", (i,))
        c.execute("delete from jobs where item_id=%s", (i,))
        c.execute("delete from versions where item_id=%s", (i,))
        c.execute("update events set item_id=null where item_id=%s", (i,))
        c.execute("delete from items where id=%s", (i,))
        for value in r["content"]["media"]:
            c.execute(
                "delete from attachments where digest=%s and not exists(select 1 from versions where content->'media' ? %s)",
                (value[11:], value),
            )
        log(c, "test_removed")
        return {"removed": True}
    if r["kind"] == "test" or data.get("digest") != r["digest"]:
        raise ValueError("Versão sem autorização")
    if (
        op == "complete"
        and r["reserved_at"]
        and r["status"] == "uncertain"
        and not r["result"]
    ):
        note = data["result"].strip()
        if not 1 <= len(note) <= 500:
            raise ValueError("Resultado inválido")
        c.execute("update deliveries set result=%s where ref=%s", (note, ref))
        c.execute(
            "update items set status='done',updated_at=now() where id=%s", (r["id"],)
        )
        c.execute(
            "insert into messages(item_id,body,author) values(%s,%s,'Codex')",
            (r["id"], note),
        )
        log(c, "done", r["id"], r["version"])
        return {"done": True}
    a = r["payload"] or {}
    if (
        op not in ("read", "reserve")
        or r["reserved_at"]
        or r["status"] != "approved"
        or not r["in_window"]
        or r["revoked"] is not False
        or a.get("decision") != "approve"
        or a.get("digest") != r["digest"]
        or (r["content"]["action"] == "publish" and not a.get("public_consent"))
        or c.execute("select paused from config for share").fetchone()["paused"]
    ):
        raise ValueError("Ação bloqueada")
    if op == "read" and r["kind"] in ("approval", "publication"):
        extra = c.execute(
            "select output from continuations where item_id=%s and version=%s",
            (r["id"], r["version"]),
        ).fetchone()
        result["server_output"] = extra["output"] if extra else None
    result["content"] = r["content"]
    result["images"] = [
        base64.b64encode(verified_image(c, x[11:])).decode()
        for x in r["content"]["media"]
    ]
    if op == "reserve":
        c.execute("update deliveries set reserved_at=now() where ref=%s", (ref,))
        c.execute(
            "update items set status='uncertain',updated_at=now() where id=%s",
            (r["id"],),
        )
        c.execute(
            "update jobs set status='done' where item_id=%s and kind='approve'",
            (r["id"],),
        )
        log(c, "reserved", r["id"], r["version"])
        return {"reserved": True, "digest": r["digest"]}
    return result


if __name__ == "__main__":
    with db() as conn:
        response = run(conn, json.load(sys.stdin))
    print(json.dumps(response, default=str, ensure_ascii=False))
