"""Read quotas on the server. Stdout contains aggregates only."""
import datetime as dt
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import urllib.request


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def windows(text):
    result = {}
    for line in text.splitlines():
        fields = line.split("\t")
        if len(fields) != 4:
            continue
        group, _, value, reset = fields
        name = next((k for k in ("Claude", "Gemini") if k in group), None)
        if not name or not re.fullmatch(r"\d{1,3}%", value):
            continue
        used = 100 - int(value[:-1])
        if 0 <= used <= 100 and used > result.get(name, (-1,))[0]:
            when = dt.datetime.fromisoformat(reset)
            if when.tzinfo and when > dt.datetime.now(dt.UTC):
                result[name] = (used, when.isoformat())
    return result


def account():
    token = (Path(os.environ["CREDENTIALS_DIRECTORY"]) / "router").read_text().strip()
    request = urllib.request.Request("https://openrouter.ai/api/v1/key",
                                     headers={"Authorization": "Bearer " + token})
    with urllib.request.build_opener(NoRedirect).open(request, timeout=12) as response:
        data = json.load(response)["data"]["free_model_daily_requests"]
    used, limit = int(data["used"]), int(data["limit"])
    if used < 0 or limit <= 0:
        raise ValueError()
    return used, limit


def main():
    quotas = {}
    payload = dict(day=dt.date.today().isoformat(), quotas=quotas)
    try:
        process = subprocess.run([Path(__file__).with_name("agy"), "usage", "--json"],
                                 timeout=40, capture_output=True, check=True)
        quotas.update(windows(json.loads(process.stdout)["response"]))
    except Exception:
        print("Antigravity indisponível", file=sys.stderr)
    try:
        used, limit = account()
        payload["account"] = (used, limit)
        quotas["OpenRouter"] = (min(100, 100 * used / limit), None)
    except Exception:
        print("OpenRouter indisponível", file=sys.stderr)
    if not quotas:
        sys.exit(1)
    print(json.dumps(payload))


if __name__ == "__main__":
    main()
