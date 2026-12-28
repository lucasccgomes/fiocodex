"""Pull aggregate counts only. No public endpoint and no chat or item content."""
import argparse
import datetime as dt
import json
import os
import sqlite3
import subprocess
from pathlib import Path
from zoneinfo import ZoneInfo


def collect(start, stop):
    sql = f"""
    begin read only;
    set local timezone='America/Sao_Paulo';
    with bounds as (select date '{start}' a, date '{stop}' b),
    e as (select kind,created_at,item_id,version from events,bounds
          where created_at>=a and created_at<b),
    times as (
        select extract(epoch from d.created_at-p.created_at)/60 mins
        from e d join events p using(item_id,version)
        where p.kind='pending' and d.kind in ('approved','rejected','changes')
          and d.created_at>=p.created_at
    ),
    models as (
        select case when model in ('Codex','Gemini','OpenRouter','Claude','Opus')
          then model else 'Outros' end name, count(*) calls, sum(tokens) tokens,
          count(tokens) measured from usage,bounds
        where created_at>=a and created_at<b group by 1
    )
    select json_build_object(
      'period_start', a, 'end_exclusive', b, 'collected_at', now(),
      'events', (select json_object_agg(kind,n) from
        (select kind,count(*) n from e where kind in
        ('request','pending','approved','rejected','changes','uncertain','draft_started')
        group by kind) counts),
      'decision_minutes_median', (select round(percentile_cont(.5) within group(order by mins)::numeric,1) from times),
      'pending_now', (select count(*) from items where status='pending'),
      'usage', (select json_agg(models) from models)
    ) from bounds;
    commit;
    """
    host = subprocess.check_output(["git", "config", "--local", "fiocodex.reportHost"], text=True).strip()
    if not host or host.startswith("-") or not all(x.isalnum() or x in ".-_" for x in host):
        raise ValueError("Invalid SSH alias")
    result = subprocess.run(
        ["ssh", "-oBatchMode=yes", "-oConnectTimeout=10", host,
         "cd ~/projetos/fiocodex && docker compose exec -T db psql -X -qAt -v ON_ERROR_STOP=1 -U fio -d fio"],
        text=True, input=sql, capture_output=True, check=True, timeout=45)
    report = json.loads(result.stdout)
    router = Path.home() / ".local/share/ia-agy/usage.sqlite3"
    report["openrouter_local_all_projects"] = None
    if router.is_file():
        with sqlite3.connect(router.as_uri()+"?mode=ro", uri=True) as con:
            days, calls, tokens = con.execute(
                "select count(*),sum(calls),sum(tokens) from daily where day>=? and day<?",
                (start.isoformat(),stop.isoformat())).fetchone()
            report["openrouter_local_all_projects"] = dict(days=days,calls=calls,tokens=tokens)
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview",action="store_true")
    args = parser.parse_args()
    today = dt.datetime.now(ZoneInfo("America/Sao_Paulo")).date()
    monday = today - dt.timedelta(days=today.weekday())
    start = monday if args.preview else monday - dt.timedelta(days=7)
    result = collect(start, start+dt.timedelta(days=7))
    result["preview"] = args.preview
    os.umask(0o077)
    folder = Path(__file__).resolve().parents[1] / "reports"
    folder.mkdir(mode=0o700,exist_ok=True)
    target = folder / ("preview.json" if args.preview else f"{start}.json")
    temp = folder / f".{os.getpid()}.tmp"
    temp.write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n")
    temp.replace(target)
    print(target.read_text())
