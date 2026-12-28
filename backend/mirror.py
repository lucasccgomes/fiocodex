"""Fetch only stable FioCodex releases. Never execute or unpack the APK."""
import hashlib
import json
import re
import time
from pathlib import Path
from urllib.parse import urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener

ROOT = Path("/releases")
BASE = "https://github.com/lucasccgomes/fiocodex/releases"
TAG = re.compile(r"v[0-9]{1,8}\.[0-9]{1,8}\.[0-9]{1,8}")
LIMIT = 150 * 1024 * 1024


class TrustedRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        dest = urlsplit(newurl)
        if dest.scheme != "https" or dest.netloc not in {
            "github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com"
        }:
            raise ValueError("Unexpected redirect")
        return super().redirect_request(req, fp, code, msg, headers, newurl)


def fetch(url):
    return build_opener(TrustedRedirect()).open(
        Request(url, headers={"User-Agent": "FioCodex-Mirror"}), timeout=45
    )


def version(tag):
    if not TAG.fullmatch(tag):
        raise ValueError("Invalid version")
    return tuple(map(int, tag[1:].split(".")))


def sync(root=ROOT, get=fetch):
    latest = root / "latest.json"
    with get(BASE + "/latest/download/fiocodex-update.json") as res:
        raw = res.read(4097)
    if len(raw) > 4096:
        raise ValueError("Oversize metadata")
    info = json.loads(raw)
    tag, size, digest = (info[k] for k in ("tag_name", "size", "sha256"))
    number = version(tag)
    if type(size) is not int or not 0 < size <= LIMIT or not re.fullmatch("[0-9a-f]{64}", digest):
        raise ValueError("Invalid metadata")
    apk = root / (tag + ".apk")
    if latest.exists():
        old = json.loads(latest.read_text())
        prior = version(old["tag_name"])
        if number < prior or (number == prior and old["sha256"] != digest):
            raise ValueError("Refusing rollback or replacement")
        if number == prior and apk.exists() and apk.stat().st_size == size:
            return
    temp = root / "update.part"
    sha = hashlib.sha256()
    try:
        with get(f"{BASE}/download/{tag}/FioCodex-{tag}.apk") as res, temp.open("wb") as out:
            while chunk := res.read(131072):
                if out.tell() + len(chunk) > size:
                    raise ValueError("Oversize APK")
                sha.update(chunk)
                out.write(chunk)
        if temp.stat().st_size != size or sha.hexdigest() != digest:
            raise ValueError("Invalid APK")
        temp.replace(apk)
        meta = root / "metadata.part"
        meta.write_text(json.dumps(dict(tag_name=tag, size=size, sha256=digest)))
        meta.replace(latest)
        print("Published", tag, digest, flush=True)
        for file in sorted(root.glob("v*.apk"), key=lambda p: p.stat().st_mtime, reverse=True)[2:]:
            if file != apk and TAG.fullmatch(file.stem):
                file.unlink()
    finally:
        temp.unlink(missing_ok=True)


if __name__ == "__main__":
    while True:
        try:
            if not (ROOT / "paused").exists():
                sync()
        except Exception as exc:
            print("Mirror error:", type(exc).__name__, getattr(exc, "code", ""), flush=True)
        time.sleep(120)
