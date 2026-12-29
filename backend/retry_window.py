"""Create a fresh, time-limited approval for an expired daily delivery."""
import datetime as dt
import re
from zoneinfo import ZoneInfo

ZONE = ZoneInfo("America/Sao_Paulo")


def window(c, ref, data, now):
    match = re.fullmatch(
        r"FC-[0-9a-f]{20}-retry-(\d{8})-(09|13|19)-(\d{8})-(\d{4})", ref
    )
    if not match:
        raise ValueError("Referência de reagendamento inválida")
    day, hour, date, time = match.groups()
    start = dt.datetime.strptime(date + time, "%Y%m%d%H%M").replace(tzinfo=ZONE)
    end = start + dt.timedelta(minutes=30)
    original = f"LI-{day[:4]}-{day[4:6]}-{day[6:]}-{hour}"
    expected = (f"LinkedIn · Perfil pessoal público · {start:%d/%m/%Y %H:%M}"
                f" até {end:%d/%m/%Y %H:%M} BRT")
    if data["target"] != expected or not now <= start <= now + dt.timedelta(days=7):
        raise ValueError("Destino ou horário inválido")
    row = c.execute("""
        select d.item_id,v.content from deliveries d join items i on i.id=d.item_id
        join versions v on v.item_id=i.id and v.version=i.version
        join decisions a on a.item_id=i.id and a.version=i.version
        join devices dev on dev.id=a.device_id
        where d.ref=%s and d.kind='daily' and d.expires<=now()
        and i.status='expired' and d.reserved_at is null and d.result is null
        and not dev.revoked and a.payload->>'decision'='approve'
        and a.payload->>'public_consent'='true' and a.payload->>'digest'=v.digest
        for update of i,d""", (original,)).fetchone()
    if not row or row["content"]["body"] != data["body"]:
        raise ValueError("Prévia original indisponível ou alterada")
    if c.execute("""
        select 1 from delivery_retries r join deliveries d on d.item_id=r.replacement
        join items i on i.id=d.item_id where r.original=%s and
        (d.reserved_at is not null or d.result is not null or i.status not in ('expired','cancelled'))
    """, (row["item_id"],)).fetchone():
        raise ValueError("Já existe reagendamento ou resultado anterior")
    return row, start, end
