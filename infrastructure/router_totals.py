"""Lê somente contadores diários. Nunca envia chaves nem histórico de prompts."""

import datetime
import json
import sqlite3
import sys
from pathlib import Path

if __name__ == "__main__":
    start = datetime.date.today().replace(day=1)
    with sqlite3.connect(
        Path(sys.argv[1]).resolve().as_uri() + "?mode=ro", uri=True
    ) as conn:
        rows = conn.execute(
            "SELECT day,calls,tokens FROM daily WHERE day BETWEEN ? AND ? ORDER BY day",
            (start.isoformat(), datetime.date.today().isoformat()),
        ).fetchall()
        print(json.dumps(rows))
