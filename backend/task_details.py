"""Read-only details for one scheduled occurrence. No prompt or private task log."""
import hashlib
import re
from urllib.parse import urlsplit

def post_url(text):
    for url in re.findall(r"https://[^\s<>]+", text):
        try:
            u = urlsplit(url.rstrip(".,);"))
        except ValueError:
            continue
        if u.netloc in ("www.linkedin.com", "linkedin.com") and re.fullmatch(
            r"/(?:posts/|feed/update/)[A-Za-z0-9_:%.-]+/?", u.path
        ):
            return "https://" + u.netloc + u.path
    return ""


def details(t, delivery, state):
    d = delivery or {}
    post = bool(t.get("publication"))
    name = t.get("name", "")
    summary = ("Publicar no LinkedIn a versão aprovada dentro da janela autorizada."
               if post else t.get("summary", ""))
    result = d.get("result") or t.get("outcome") or ""
    if state != "completed":
        result = ""
    key = str(d.get("item_id") or t.get("occurrenceId") or name)
    oid = hashlib.sha256(f"{key}|{t['at']}".encode()).hexdigest()[:24]
    return dict(
        occurrenceId=oid, publication=post, category=d.get("subcategory") or "",
        steps=t.get("steps", [])[:12], summary=summary, result=result[:500],
        publishedUrl=post_url(result) if post else "",
        startedAt=d.get("started") or t.get("startedAt") or t.get("running") or None,
        finishedAt=d.get("finished") or t.get("finishedAt") or None,
        recovered=bool(d.get("recovered")), environment=t.get("environment", ""),
        recurrence=t.get("recurrence", ""), reportId=t.get("reportId"),
        originalAt=t["at"] if d.get("recovered") else None,
        replacementAt=d.get("replacement_at"),
    )
