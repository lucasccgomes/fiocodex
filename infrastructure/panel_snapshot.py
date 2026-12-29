"""Local indicator integration. Only export numeric usage and reset times."""
import datetime as dt
import json
import os
import time
from pathlib import Path

PATH = Path.home() / ".cache" / "fiocodex" / "quotas.json"


def snapshot(codex, groups, quota, counts, now):
    rows = {}
    for name, windows in zip(("Codex", "Claude", "Gemini"), (codex, *groups)):
        if not windows:
            continue
        _, percent, label = max(windows, key=lambda row: row[1])
        reset = None
        for year in (now.year, now.year + 1):
            try:
                date = dt.datetime.strptime(f"{year} {label}", "%Y %d/%m às %H:%M")
            except ValueError:
                continue
            seconds = date.timestamp() - now.timestamp()
            if -60 < seconds < 32 * 86400:
                reset = date.astimezone().isoformat()
                break
        rows[name] = [int(percent), reset]
    if quota and quota["limit"] > 0:
        rows["OpenRouter"] = [min(100, 100 * quota["used"] / quota["limit"]), None]
    return dict(quotas=rows, day=now.date().isoformat(), counts=list(map(int, counts)))


def save(codex, groups, quota, counts):
    data = snapshot(codex, groups, quota, counts, dt.datetime.now())
    PATH.parent.mkdir(mode=0o700, parents=True, exist_ok=True)
    tmp = PATH.with_suffix(".tmp")
    tmp.write_text(json.dumps(data))
    os.replace(tmp, PATH)


if __name__ == "__main__":
    if PATH.exists() and 0 <= time.time() - PATH.stat().st_mtime < 100:
        print(PATH.read_text())
