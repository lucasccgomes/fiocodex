import asyncio
import hashlib
import json
import secrets
import time
from contextlib import asynccontextmanager
from pathlib import Path
from tasks import agenda
from typing import Annotated, Literal
from uuid import UUID

import psutil
import psycopg
from fastapi import (
    Depends,
    FastAPI,
    Header,
    HTTPException,
    Request,
    WebSocket,
    WebSocketDisconnect,
)
from fastapi.responses import JSONResponse, FileResponse, Response
from mirror import ROOT as RELEASES, TAG
from psycopg.rows import dict_row
from psycopg.types.json import Jsonb
from pydantic import BaseModel, ConfigDict, Field, StringConstraints

MODELS = [
    "Codex",
    "Gemini",
    "Claude",
    "Opus",
    "OpenRouter",
]
ROUTER_MODELS = [
    "GLM 5.3",
    "Nemotron 3 Ultra",
    "INTELLECT-4",
    "Particle-1",
    "Flint 1.1",
    "Gemma 4 31B",
    "Gemma 4 26B",
    "Nemotron Super VL",
    "Nemotron Lightning",
    "Nemotron Nano Omni",
    "Liquid LFM-3",
]
MODELS.extend(ROUTER_MODELS)
Name = Annotated[
    str, StringConstraints(strip_whitespace=True, min_length=1, max_length=120)
]
Body = Annotated[
    str, StringConstraints(strip_whitespace=True, min_length=1, max_length=32000)
]
Action = Literal[
    "review", "plan", "edit", "commit", "push", "pr", "deploy", "publish", "chat"
]


class Form(BaseModel):
    model_config = ConfigDict(extra="forbid", str_strip_whitespace=True)


class Pair(Form):
    code: Name
    name: Name


class Category(Form):
    name: Name
    parent: str = Field("", max_length=120)


class Update(Form):
    name: Name | None = None
    muted: bool | None = None
    archived: bool | None = None


class Pause(Form):
    paused: bool = Field(strict=True)


class Message(Form):
    body: Body


class Item(Message):
    category: Name
    subcategory: str = Field("", max_length=120)
    title: Name
    model: Name


class Proposal(Message):
    target: Name
    action: Action
    branch: str = Field("", max_length=180)
    diff: str = Field("", max_length=50000)
    media: list[
        Annotated[
            str,
            StringConstraints(
                pattern=r"^(https://[^\s@?#]+|fio:sha256:[0-9a-f]{64})$",
                max_length=1000,
            ),
        ]
    ] = Field(default_factory=list, max_length=10)


class Decision(Form):
    version: int = Field(gt=0, strict=True)
    digest: str = Field(pattern="^[0-9a-f]{64}$")
    decision: Literal["approve", "reject", "revise"]
    comment: str = Field("", max_length=4000)
    request_id: UUID
    public_consent: bool = Field(False, strict=True)


def db():
    return psycopg.connect(
        row_factory=dict_row, connect_timeout=4, options="-c statement_timeout=5000"
    )


def sha(value):
    return hashlib.sha256(value.encode()).hexdigest()


def log(c, kind, item=None, version=None):
    c.execute(
        "insert into events(kind,item_id,version) values(%s,%s,%s)",
        (kind, item, version),
    )
    c.execute("select pg_notify('fio_change','refresh')")


def init():
    with db() as c:
        c.execute(Path(__file__).with_name("schema.sql").read_text())
        if not c.execute("select 1 from categories limit 1").fetchone():
            for parent, name in [
                ("", "LinkedIn"),
                ("", "Projetos"),
                ("LinkedIn", "Syncra Web"),
                ("LinkedIn", "Dia a Dia"),
                ("Projetos", "FioCodex"),
            ]:
                c.execute(
                    "insert into categories(parent,name) values(%s,%s) on conflict do nothing",
                    (parent, name),
                )


@asynccontextmanager
async def lifespan(app):
    init()
    yield


app = FastAPI(lifespan=lifespan, docs_url=None, redoc_url=None, openapi_url=None)


@app.middleware("http")
async def guard(req: Request, call_next):
    if req.method in ("POST", "PATCH"):
        length = req.headers.get("content-length", "")
        if not length.isdecimal() or len(length) > 8 or int(length) > 200000:
            return JSONResponse({"detail": "Tamanho inválido"}, 413)
    response = await call_next(req)
    response.headers["Cache-Control"] = "no-store"
    return response


@app.exception_handler(psycopg.errors.UniqueViolation)
def conflict(req, exc):
    return JSONResponse({"detail": "Registro já existe"}, 409)


@app.get("/health")
def health():
    with db() as c:
        c.execute("select 1")
    return {"ok": True}


def authenticate(c, header):
    if not header.startswith("Bearer ") or len(header) > 256:
        raise HTTPException(401, "Pareamento necessário")
    device = c.execute(
        "select id from devices where hash=%s and not revoked and expires_at>now() for share",
        (sha(header[7:]),),
    ).fetchone()
    if not device:
        raise HTTPException(401, "Sessão inválida")
    return device["id"]


def session(authorization: str = Header("")):
    with db() as c:
        yield c, authenticate(c, authorization)


Session = Annotated[tuple, Depends(session)]


def store_image(c, data):
    if not 0 < len(data) <= 8388608 or not data.startswith(
        (b"\x89PNG\r\n\x1a\n", b"\xff\xd8\xff")
    ):
        raise ValueError("Use PNG ou JPEG até 8 MiB")
    digest = hashlib.sha256(data).hexdigest()
    c.execute(
        "insert into attachments values (%s,%s) on conflict do nothing", (digest, data)
    )
    return "fio:sha256:" + digest


def verified_image(c, digest):
    row = c.execute(
        "select data from attachments where digest=%s", (digest,)
    ).fetchone()
    if not row or hashlib.sha256(row["data"]).hexdigest() != digest:
        raise HTTPException(404, "Anexo indisponível")
    return row["data"]


@app.get("/v1/images/{digest}")
def image(digest: str, s: Session):
    data = verified_image(s[0], digest)
    mime = "image/png" if data.startswith(b"\x89PNG") else "image/jpeg"
    return Response(
        data, media_type=mime, headers={"X-Content-Type-Options": "nosniff"}
    )


def release_info():
    try:
        return json.loads((RELEASES / "latest.json").read_text())
    except FileNotFoundError:
        return {}


@app.get("/v1/updates/latest")
def latest_release(s: Session):
    info = release_info()
    if not info:
        raise HTTPException(404)
    return info


@app.get("/v1/updates/{tag}.apk")
def release_file(tag: str, s: Session):
    if not TAG.fullmatch(tag) or not (RELEASES / f"{tag}.apk").is_file():
        raise HTTPException(404)
    print("Serving paired APK", tag, flush=True)
    return FileResponse(
        RELEASES / f"{tag}.apk", media_type="application/vnd.android.package-archive"
    )


@app.post("/v1/pair")
def pair(data: Pair):
    epoch = int(time.time() // 60)
    with db() as c:
        c.execute("delete from attempts where epoch<%s", (epoch - 2,))
        n = c.execute(
            "insert into attempts values (%s,1) on conflict(epoch) do update set n=attempts.n+1 returning n",
            (epoch,),
        ).fetchone()["n"]
    if n > 10:
        raise HTTPException(429, "Aguarde um minuto")
    with db() as c:
        if not c.execute(
            "delete from pairing where hash=%s and expires_at>now() returning 1",
            (sha(data.code),),
        ).fetchone():
            raise HTTPException(401, "Código inválido ou expirado")
        token = secrets.token_urlsafe(40)
        d = c.execute(
            "insert into devices(name,hash,expires_at) values(%s,%s,now()+interval '30 days') returning id,expires_at",
            (data.name, sha(token)),
        ).fetchone()
        log(c, "paired")
        return {"token": token, "device_id": d["id"], "expires_at": d["expires_at"]}


@app.delete("/v1/devices/{id}")
def revoke(id: UUID, s: Session):
    c, _ = s
    if not c.execute(
        "update devices set revoked=true where id=%s and not revoked", (id,)
    ).rowcount:
        raise HTTPException(404)
    log(c, "revoked")
    return {"ok": True}


@app.post("/v1/categories")
def add_category(data: Category, s: Session):
    c, _ = s
    if (
        data.parent
        and not c.execute(
            "select 1 from categories where parent='' and name=%s and not archived for share",
            (data.parent,),
        ).fetchone()
    ):
        raise HTTPException(422, "Categoria principal inválida")
    row = c.execute(
        "insert into categories(name,parent) values(%s,%s) returning id",
        (data.name, data.parent),
    ).fetchone()
    log(c, "category")
    return row


@app.patch("/v1/categories/{id}")
def update_category(id: UUID, data: Update, s: Session):
    c, _ = s
    old = c.execute("select * from categories where id=%s for update", (id,)).fetchone()
    if not old:
        raise HTTPException(404)
    if data.name and data.name != old["name"]:
        if old["parent"]:
            c.execute(
                "update items set subcategory=%s where category=%s and subcategory=%s",
                (data.name, old["parent"], old["name"]),
            )
        else:
            c.execute(
                "update categories set parent=%s where parent=%s",
                (data.name, old["name"]),
            )
            c.execute(
                "update items set category=%s where category=%s",
                (data.name, old["name"]),
            )
    c.execute(
        "update categories set name=coalesce(%s,name), muted=coalesce(%s,muted), archived=coalesce(%s,archived) where id=%s",
        (data.name, data.muted, data.archived, id),
    )
    log(c, "category")
    return {"ok": True}


@app.post("/v1/pause")
def pause(data: Pause, s: Session):
    c, _ = s
    c.execute("update config set paused=%s", (data.paused,))
    log(c, "paused" if data.paused else "resumed")
    return {"paused": data.paused}


def version(c, id, v, content):
    digest = sha(json.dumps([str(id), v, content], sort_keys=True, ensure_ascii=False))
    c.execute(
        "insert into versions values(%s,%s,%s,%s)", (id, v, Jsonb(content), digest)
    )
    return digest


@app.post("/v1/items")
def create(data: Item, s: Session):
    c, _ = s
    if data.category == "Conversas" and data.model != "Codex":
        raise HTTPException(422, "Selecione Codex para a conversa direta")
    if data.model not in MODELS:
        raise HTTPException(422, "Modelo desconhecido")
    for parent, name in [("", data.category), (data.category, data.subcategory)]:
        if (
            name
            and not c.execute(
                "select 1 from categories where parent=%s and name=%s and not archived for share",
                (parent, name),
            ).fetchone()
        ):
            raise HTTPException(422, "Categoria inválida")
    i = c.execute(
        "insert into items(category,subcategory,title,model,status) values (%s,%s,%s,%s,'request') returning id",
        (data.category, data.subcategory, data.title, data.model),
    ).fetchone()["id"]
    version(
        c, i, 1, Proposal(body=data.body, action="chat", target=data.model).model_dump()
    )
    c.execute("insert into jobs(item_id,version,kind) values(%s,1,'request')", (i,))
    log(c, "request", i, 1)
    return {"id": i}


@app.post("/v1/items/{id}/messages")
def message(id: UUID, data: Message, s: Session):
    c, _ = s
    it = c.execute("select * from items where id=%s for update", (id,)).fetchone()
    if not it:
        raise HTTPException(404)
    from failure_reviews import enqueue
    msg = c.execute(
        "insert into messages(item_id,body,author) values(%s,%s,'Você') returning id",
        (id, data.body),
    ).fetchone()
    enqueue(c, id, msg["id"], data.body)
    if it["category"] == "Conversas" and it["model"] == "Codex":
        if it["status"] not in ("done", "uncertain"):
            raise HTTPException(409, "Aguarde a resposta anterior")
        v = it["version"] + 1
        version(
            c,
            id,
            v,
            Proposal(body=data.body, action="chat", target="Codex").model_dump(),
        )
        c.execute(
            "update items set status='request', version=%s, updated_at=now() where id=%s",
            (v, id),
        )
        c.execute(
            "insert into jobs(item_id,version,kind) values(%s,%s,'request')", (id, v)
        )
    elif (
        it["status"] in ("pending", "approved", "changes")
        and data.body.casefold() == "cancelar"
    ):
        if c.execute(
            "select 1 from deliveries where item_id=%s and reserved_at is null", (id,)
        ).fetchone():
            c.execute(
                "update items set status='cancelled',updated_at=now() where id=%s",
                (id,),
            )
            c.execute(
                "update jobs set status='done' where item_id=%s and status='queued'",
                (id,),
            )
            log(c, "cancelled", id, it["version"])
    log(c, "message", id, it["version"])
    return {"ok": True}


def propose(c, id, data: Proposal):
    it = c.execute("select * from items where id=%s for update", (id,)).fetchone()
    if not it or it["status"] not in ("request", "changes", "pending"):
        raise ValueError("Sem solicitação aberta")
    if data.action in ("commit", "push", "pr", "deploy", "edit") and not (
        data.branch and data.diff
    ):
        raise ValueError("Informe branch e alterações")
    v = it["version"] + 1
    digest = version(c, id, v, data.model_dump())
    c.execute(
        "update items set status='pending',version=%s,updated_at=now() where id=%s",
        (v, id),
    )
    c.execute(
        "update jobs set status='done' where item_id=%s and kind in ('request','revise')",
        (id,),
    )
    log(c, "pending", id, v)
    return digest


@app.post("/v1/items/{id}/notice/{operation}")
def organize_notice(id: UUID, operation: Literal["read", "archive", "reopen", "resolve"], s: Session):
    c, _ = s
    row = c.execute("""
        select i.version from items i join deliveries d on d.item_id=i.id
        where i.id=%s and d.kind='notice' for update of i
    """, (id,)).fetchone()
    if not row:
        raise HTTPException(404, "Aviso não encontrado")
    c.execute("""
        insert into notice_state(item_id,seen,archived,resolved)
        values(%s,true,%s,%s)
        on conflict(item_id) do update set seen=true,
          archived=case when %s='read' then notice_state.archived else excluded.archived end,
          resolved=case when %s in ('resolve','reopen') then excluded.resolved else notice_state.resolved end
    """, (id, operation == "archive", operation == "resolve", operation, operation))
    log(c, "notice_" + operation, id, row["version"])
    return {"ok": True}


@app.post("/v1/items/{id}/decision")
def decide(id: UUID, data: Decision, s: Session):
    c, device = s
    if data.decision == "revise" and not data.comment:
        raise HTTPException(422, "Descreva o ajuste")
    row = c.execute(
        """select i.status,i.version,v.digest,v.content from items i join versions v
      on v.item_id=i.id and v.version=i.version where i.id=%s for update of i""",
        (id,),
    ).fetchone()
    if not row:
        raise HTTPException(404)
    if c.execute("select 1 from deliveries where item_id=%s and kind='notice'", (id,)).fetchone():
        raise HTTPException(409, "Aviso informativo. Use a central de avisos.")
    payload = data.model_dump(mode="json")
    prev = c.execute(
        "select * from decisions where request_id=%s", (data.request_id,)
    ).fetchone()
    if prev:
        if (
            prev["item_id"] == id
            and prev["device_id"] == device
            and prev["payload"] == payload
        ):
            return {"ok": True, "replay": True}
        raise HTTPException(409, "Identificador reutilizado")
    if (
        row["status"] != "pending"
        or row["version"] != data.version
        or row["digest"] != data.digest
    ):
        raise HTTPException(409, "Recarregue a versão atual")
    if c.execute(
        "select 1 from deliveries where item_id=%s and (expires<=now() or (kind='daily' and starts<=now()))",
        (id,),
    ).fetchone():
        raise HTTPException(409, "Prazo encerrado")
    if data.decision == "approve":
        if row["content"]["action"] == "publish" and not data.public_consent:
            raise HTTPException(403, "Confirme a publicação pública desta versão")
        if row["content"]["target"] == "TESTE · Sem publicação":
            raise HTTPException(409, "Teste sem publicação")
        for ref in row["content"].get("media", []):
            if not ref.startswith("fio:sha256:"):
                raise HTTPException(409, "A aprovação de mídia exige anexos imutáveis")
            verified_image(c, ref[11:])
    status = {"approve": "approved", "reject": "rejected", "revise": "changes"}[
        data.decision
    ]
    c.execute(
        "insert into decisions values(%s,%s,%s,%s,%s)",
        (data.request_id, id, data.version, device, Jsonb(payload)),
    )
    c.execute("update items set status=%s,updated_at=now() where id=%s", (status, id))
    from failure_reviews import enqueue
    msg = None
    if data.comment:
        msg = c.execute(
            "insert into messages(item_id,body,author) values(%s,%s,'Você') returning id",
            (id, data.comment),
        ).fetchone()["id"]
    if msg or data.decision == "reject":
        enqueue(c, id, msg, data.comment, reject=data.decision == "reject")
    if (
        data.decision != "reject"
        and not c.execute("select 1 from deliveries where item_id=%s", (id,)).fetchone()
    ):
        c.execute(
            "insert into jobs(item_id,version,kind) values(%s,%s,%s)",
            (id, data.version, data.decision),
        )
    if data.decision == "approve":
        c.execute(
            """insert into continuations(item_id,version)
                     select item_id,%s from deliveries where item_id=%s
                     and kind in ('approval','publication')""",
            (data.version, id),
        )
    log(c, status, id, data.version)
    return {"ok": True, "status": status}


def usage(c):
    providers = {
        r["model"]: r
        for r in c.execute(
            "select * from providers where updated_at>now()-interval '10 minutes'"
        )
    }
    for row in c.execute(
        """select * from panel_quotas
            where updated_at > now() - interval '3 minutes'
            and (reset_at is null or reset_at > now())"""
    ):
        row["status"] = "exhausted" if row["quota_percent"] >= 100 else "available"
        providers[row["model"]] = row
        if row["model"] == "Claude":
            providers["Opus"] = row
    totals = c.execute(
        """select model, project, count(*) calls,
        case when count(tokens)=count(*) then sum(tokens) end tokens,
        count(*) filter(where created_at>=current_date) daily,
        case when count(*) filter(where created_at>=current_date and tokens is null)=0
          then sum(tokens) filter(where created_at>=current_date) end daily_tokens
        from usage where created_at>=date_trunc('month',now()) group by model,project"""
    ).fetchall()
    external = c.execute(
        """with local_day as (
        select (now() at time zone 'America/Sao_Paulo')::date as today)
        select sum(calls) calls, sum(tokens) tokens,
        sum(calls) filter(where day=today) daily,
        sum(tokens) filter(where day=today) daily_tokens
        from router_totals cross join local_day where day between date_trunc('month',today)::date and today"""
    ).fetchone()
    result = []
    for m in MODELS:
        rows = [r for r in totals if r["model"] == m]
        if m == "OpenRouter" and external["calls"] is not None:
            rows = [dict(external, project="Total do Antigravity")]
        p = providers.get(m, {})

        def total(k, rows=rows):
            values = [r[k] for r in rows if k != "daily_tokens" or r["daily"]]
            return sum(values) if values and None not in values else None

        result.append(
            {
                "name": m,
                "provider": "OpenRouter" if m in ROUTER_MODELS else None,
                "free_used": p.get("free_used"),
                "free_limit": p.get("free_limit"),
                "status": p.get("status", "unknown"),
                "calls_today": total("daily"),
                "calls_month": total("calls"),
                "tokens_today": total("daily_tokens"),
                "tokens_month": total("tokens"),
                "projects": [
                    {
                        "project": r["project"],
                        "calls": r["calls"],
                        "tokens": r["tokens"],
                    }
                    for r in rows
                ],
                "quota_percent": p.get("quota_percent"),
                "reset_at": p.get("reset_at"),
            }
        )
    return result


@app.get("/v1/state")
def state(s: Session):
    c, dev = s
    items = c.execute(
        """select i.*,v.digest,v.content,prev.content->>'body' previous_body,
        (d.item_id is not null) as notice, d.starts as "noticeAt",
        coalesce(n.seen,i.status='approved') as seen,
        coalesce(n.archived,i.status in ('approved','rejected','cancelled','expired')) as archived, coalesce(n.resolved,false) as resolved,
        coalesce(d.expires>now() and i.status not in ('rejected','cancelled','expired'),false) as "noticeActive",
        coalesce(r.phase,'') as "reviewPhase"
        from items i join versions v on i.id=v.item_id and i.version=v.version
        left join versions prev on prev.item_id=i.id and prev.version=i.version-1
        left join deliveries d on d.item_id=i.id and d.kind='notice'
        left join notice_state n on n.item_id=d.item_id
        left join lateral (
          select case when closed_at is not null then 'reported'
                      when claimed_at is not null then 'running' else 'queued' end phase
          from failure_reviews where notice=d.item_id and not cancelled
          order by (closed_at is null) desc, created_at desc limit 1
        ) r on true
        order by i.updated_at desc limit 200"""
    ).fetchall()
    for item in items:
        item.update(item.pop("content"))
    return {
        "items": items,
        **agenda(c, c.execute("select paused from config").fetchone()["paused"]),
        "categories": c.execute(
            "select * from categories order by parent,name"
        ).fetchall(),
        "messages": c.execute(
            "select * from (select * from messages order by created_at desc limit 500) recent order by created_at"
        ).fetchall(),
        "events": c.execute(
            "select id,item_id,kind,version,created_at from events order by seq desc limit 250"
        ).fetchall(),
        "devices": c.execute(
            "select id,name,id=%s as current,expires_at from devices where not revoked and expires_at>now()",
            (dev,),
        ).fetchall(),
        "models": usage(c),
        "server": {
            "paused": c.execute("select paused from config").fetchone()["paused"],
            "cpu_percent": psutil.cpu_percent(interval=0.1),
            "ram_percent": psutil.virtual_memory().percent,
            "disk_percent": psutil.disk_usage("/").percent,
            "services": ["API", "PostgreSQL"],
            "queued": c.execute(
                "select count(*) n from jobs where status='queued'"
            ).fetchone()["n"],
        },
    }


@app.get("/v1/items/{id}/versions")
def versions(id: UUID, s: Session):
    return (
        s[0]
        .execute("select * from versions where item_id=%s order by version desc", (id,))
        .fetchall()
    )


def current_event(header):
    with db() as c:
        authenticate(c, header)
        return c.execute("select max(seq) value from events").fetchone()["value"]


@app.websocket("/v1/events")
async def changes(ws: WebSocket):
    header = ws.headers.get("authorization", "")
    try:
        previous = await asyncio.to_thread(current_event, header)
        tag = release_info().get("tag_name")
        await ws.accept()
        while True:
            try:
                if (await asyncio.wait_for(ws.receive(), timeout=4))[
                    "type"
                ] == "websocket.disconnect":
                    return
                await ws.close(1008)
                return
            except TimeoutError:
                current = await asyncio.to_thread(current_event, header)
                latest = release_info().get("tag_name")
                if latest and latest != tag:
                    await ws.send_json({"type": "update", "version": latest})
                    tag = latest
                if current != previous:
                    await ws.send_json({"type": "refresh"})
                    previous = current
    except HTTPException:
        await ws.close(1008)
    except WebSocketDisconnect:
        return


@app.get("/v1/alerts")
def alerts(s: Session):
    rows = (
        s[0]
        .execute(
            """
        select i.id, i.version from items i
        where i.status='pending' and not exists (
          select 1 from notice_state n where n.item_id=i.id and n.seen
        ) and not exists (
          select 1 from categories c where (c.archived or c.muted)
          and ((c.parent='' and c.name=i.category)
            or (c.parent=i.category and c.name=i.subcategory))
        ) order by i.updated_at desc limit 500
    """
        )
        .fetchall()
    )
    return {"pending": [f"{r['id']}:{r['version']}" for r in rows]}
