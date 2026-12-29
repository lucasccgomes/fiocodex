"""Private, one-shot diagnostic work. No publishing or model calls here."""
import hashlib
import json
import re
import sys
from uuid import UUID


def intent(body):
    text = " ".join(body.casefold().split())
    retry = bool(re.search(
        r"\b(reagendar|retentar|tentar novamente|tente novamente|nova tentativa)\b", text
    ))
    if re.search(r"\b(não|nao|nunca|sem|cancelar)\b", text):
        return "diagnose"
    gemini = bool(re.search(r"\bgemini\b", text))
    if retry:
        return "retry_gemini" if gemini else "retry"
    return "gemini" if gemini else "diagnose"


def reply(c, item, text):
    from main import log
    c.execute("insert into messages(item_id,body,author) values(%s,%s,'Codex')",
              (item, text))
    v = c.execute("update items set updated_at=now() where id=%s returning version",
                  (item,)).fetchone()
    log(c, "message", item, v["version"])


def enqueue(c, item, message, body, reject=False):
    # The caller holds the item lock. Never consume arbitrary app-created items.
    if not c.execute("""
        select 1 from deliveries d join items i on i.id=d.item_id
        where i.id=%s and i.category='Automações' and i.subcategory='Falhas'
        and d.kind='notice' and d.expires>now() and d.ref like 'INFO-%%'
    """, (item,)).fetchone():
        return
    if reject or body.strip().casefold() == "cancelar":
        c.execute("update failure_reviews set cancelled=true where notice=%s and closed_at is null",
                  (item,))
        return
    if not body.strip() or not message:
        return
    kind = intent(body)
    key = hashlib.sha256(" ".join(body.casefold().split()).encode()).hexdigest()
    row = c.execute("""
        insert into failure_reviews(notice,message_id,fingerprint,intent)
        select %s,%s,%s,%s where exists (
          select 1 from items where id=%s and status not in ('rejected','cancelled','expired'))
        on conflict do nothing returning id
    """, (item, message, key, kind, item)).fetchone()
    if row:
        note = "Pedido de análise registrado para o Codex."
        if "gemini" in kind:
            note += " A participação do Gemini depende de pedido direto no chat e disponibilidade."
        if "retry" in kind:
            note += " Vou conferir a tentativa anterior. Publicar fora do prazo exige nova aprovação."
        reply(c, item, note + " Nenhuma publicação foi autorizada por este comentário.")


BASE = """
 from failure_reviews r join deliveries d on d.item_id=r.notice
 join items i on i.id=r.notice
 where not r.cancelled and r.closed_at is null and d.kind='notice'
 and d.expires>now() and i.status not in ('cancelled','rejected','expired')
 and not (select paused from config where id=1)
"""


def operate(c, data):
    op = data["op"]
    if op == "list":
        return c.execute("select r.id,d.ref,r.intent" + BASE + """
            and r.claimed_at is null order by r.created_at limit 30""").fetchall()
    key = UUID(data["id"])
    row = c.execute("select r.id,d.ref,r.intent,r.notice,r.claimed_at,r.message_id" +
                    BASE + " and r.id=%s for update of i,r", (key,)).fetchone()
    if not row or row["ref"] != data["ref"]:
        return {}
    if op == "claim" and not row["claimed_at"]:
        c.execute("update failure_reviews set claimed_at=now() where id=%s", (key,))
        return {"claimed": True, "id": key, "intent": row["intent"]}
    if op == "read" and row["claimed_at"]:
        return c.execute("""
          select m.body as comment,v.content->>'body' as notice,r.intent
          from failure_reviews r join messages m on m.id=r.message_id
          join items i on i.id=r.notice join versions v on v.item_id=i.id and v.version=i.version
          where r.id=%s and m.item_id=i.id and m.author='Você'
        """, (key,)).fetchone()
    if op == "finish" and row["claimed_at"]:
        result = data.get("result", "").strip()
        if not 1 <= len(result) <= 600:
            raise ValueError("Resultado inválido")
        c.execute("update failure_reviews set closed_at=now() where id=%s", (key,))
        reply(c, row["notice"], "Análise do Codex · " + result)
        return {"closed": True}
    return {}


if __name__ == "__main__":
    from main import db
    with db() as conn:
        result = operate(conn, json.load(sys.stdin))
    print(json.dumps(result, default=str, ensure_ascii=False))
