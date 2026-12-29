"""Update paired devices from the desktop indicator via admin stdin only."""
import datetime as dt
import sys
from typing import Annotated, Literal

from pydantic import AwareDatetime, BaseModel, ConfigDict, Field

from main import db, log

Percent = Annotated[float, Field(ge=0, le=100)]
Count = Annotated[int, Field(strict=True, ge=0)]


class Snapshot(BaseModel):
    model_config = ConfigDict(extra="forbid")
    quotas: dict[Literal["Codex", "Gemini", "Claude", "OpenRouter"],
                 tuple[Percent, AwareDatetime | None]]
    day: dt.date
    counts: tuple[Count, Count]


def update(c, data):
    c.execute("delete from panel_quotas")
    for model, (percent, reset) in data.quotas.items():
        c.execute("insert into panel_quotas(model,quota_percent,reset_at) values(%s,%s,%s)",
                  (model, percent, reset))
    c.execute("""insert into router_totals values (%s,%s,%s)
        on conflict(day) do update set calls=excluded.calls,tokens=excluded.tokens
        where router_totals.calls <= excluded.calls and router_totals.tokens <= excluded.tokens""",
              (data.day, *data.counts))
    log(c, "usage")


if __name__ == "__main__":
    raw = sys.stdin.read(4096)
    if raw.strip():
        with db() as conn:
            update(conn, Snapshot.model_validate_json(raw))
