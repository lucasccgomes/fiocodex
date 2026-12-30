"""Read-only projection of schedule and delivery records for paired devices."""

import json
from task_details import details
import time
from pathlib import Path
from zoneinfo import ZoneInfo
from datetime import datetime

ZONE = ZoneInfo("America/Sao_Paulo")
FILE = Path("/agenda/tasks.json")


def project(t, d, now, offline, paused):
    at, end = t["at"], t["expires"]
    due = now >= at
    aid = str(d["item_id"]) if d else None
    approval = (
        ("approved" if d["status"] in ("done", "uncertain") else d["status"])
        if d
        else ("required" if t.get("publication") else t["approval"])
    )
    state, why = "scheduled", ""
    if not d and t.get("publication") and due and (offline or t.get("missed")):
        state, why = (
            "expired" if now >= end else "waiting"
        ), "Linux indisponível. Nenhuma prévia disponível."
    elif d and d.get("recovered"):
        state, why, approval = "completed", "Publicada após nova aprovação em outro horário.", "approved"
    elif d and d["result"]:
        state = "completed"
    elif d and d["reserved_at"]:
        state, why = "uncertain", "Ação reservada. Aguardando confirmação do resultado."
    elif approval in ("rejected", "cancelled"):
        state, why = "cancelled", "Proposta recusada ou cancelada."
    elif t.get("failed") and t.get("missed"):
        state, why = "failed", "Linux indisponível no fim do prazo."
    elif t.get("failed"):
        state, why = "failed", t.get("failure") or "A rotina informou uma falha. Confira o chat de origem."
    elif t.get("done") and not t.get("publication"):
        state = "completed"
    elif due and t.get("publication") and not d:
        state, why = "skipped", "Nenhuma prévia encontrada para este horário."
    elif due and approval in ("pending", "changes", "expired"):
        state, why = "skipped", "Sem aprovação válida no horário previsto."
    elif now >= end:
        state = "expired"
        why = (
            "Linux indisponível no fim do prazo."
            if t.get("missed")
            else "Prazo encerrado sem confirmação de execução."
        )
    elif due and offline:
        state, why = (
            "waiting",
            "Linux sem conexão com o monitor. Pode estar desligado ou suspenso.",
        )
    elif due and paused and t.get("publication"):
        state, why = "waiting", "Automações pausadas."
    elif t.get("done") and t.get("publication"):
        state, why = "uncertain", "Ciclo encerrado sem confirmação de publicação."
    elif t.get("running"):
        state = "running"
        if now - t["running"] > 5400:
            state, why = (
                "uncertain",
                "Sem confirmação de conclusão há mais de 90 minutos.",
            )
    elif due and now - at > (2400 if t.get("relay") else 720):
        state, why = "delayed", "O início da rotina ainda não foi confirmado."
    elif due:
        state = "due"
    if state == "completed" and approval == "possible":
        approval = "none"
    return dict(
        at=at,
        deadline=end,
        title=d["title"] if d else t["name"],
        state=state,
        reason=why,
        approval=approval,
        itemId=aid,
        **details(t, d, state),
    )


def agenda(c, paused):
    now = int(time.time())
    try:
        snapshot = json.loads(FILE.read_text())
        tasks = snapshot["tasks"]
        if not isinstance(tasks, list) or not 0 <= now - snapshot["updated"] < 240:
            snapshot = None
    except (OSError, ValueError, KeyError, TypeError):
        snapshot = None
    offline = bool(snapshot and now - snapshot["beat"] > 180)
    day = datetime.fromtimestamp(now, ZONE).replace(
        hour=0, minute=0, second=0, microsecond=0
    )
    start = int(day.timestamp()) - 7 * 86400
    stop = start + 39 * 86400
    daily = {
        int(d["at"]): d
        for d in c.execute(
            """
        select extract(epoch from d.starts)::bigint as at, d.item_id,
            coalesce(x.result,d.result) as result, d.reserved_at, i.title, i.status,i.subcategory,
            extract(epoch from coalesce(x.reserved_at,d.reserved_at))::bigint as started,
            extract(epoch from (select max(e.created_at) from events e
                where e.item_id=coalesce(x.item_id,d.item_id) and e.kind='done'))::bigint as finished,
            x.result is not null as recovered, extract(epoch from x.starts)::bigint as replacement_at
        from deliveries d join items i on i.id=d.item_id
        left join lateral (select z.* from delivery_retries r join deliveries z on z.item_id=r.replacement
            where r.original=d.item_id and z.result is not null order by z.starts desc limit 1) x on true
        where d.kind='daily' and d.starts>=to_timestamp(%s) and d.starts<to_timestamp(%s)
    """,
            (start, stop),
        )
    }
    rows = []
    scheduled = snapshot["tasks"] if snapshot else []
    refs = [t["reportRef"] for t in scheduled if t.get("reportRef")]
    reports = {d["ref"]:str(d["item_id"]) for d in c.execute(
        "select ref,item_id from deliveries where kind='notice' and ref=any(%s)", (refs,)
    )} if refs else {}
    for t in scheduled:
        if t.get("reportRef") in reports:
            t["reportId"] = reports[t["reportRef"]]
        if not start <= t["at"] < stop:
            continue
        d = daily.pop(t["at"], None) if t.get("publication") else None
        rows.append(project(t, d, now, offline, paused))
    for at, d in daily.items():
        rows.append(
            project(
                dict(at=at, expires=at + 1800, publication=True),
                d,
                now,
                offline,
                paused,
            )
        )
    for retry in c.execute("""
        select extract(epoch from d.starts)::bigint as at, extract(epoch from d.expires)::bigint as deadline,
               d.item_id, d.result, d.reserved_at, i.title, i.status, orig.subcategory,
               extract(epoch from d.reserved_at)::bigint as started
        from delivery_retries r join deliveries d on d.item_id=r.replacement
        join items orig on orig.id=r.original join items i on i.id=d.item_id where d.starts>=to_timestamp(%s) and d.starts<to_timestamp(%s)
        and d.result is null and i.status not in ('expired','cancelled','rejected')
    """, (start, stop)):
        rows.append(project(dict(at=retry["at"], expires=retry["deadline"], publication=True),
                            retry, now, offline, paused))
    return dict(
        tasks=sorted(rows, key=lambda r: r["at"]),
        scheduleOnline=bool(snapshot),
        linuxOffline=offline,
    )
