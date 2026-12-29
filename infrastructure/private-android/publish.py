import hashlib, json, os, re, sys
from pathlib import Path

tag, digest, commit, code = sys.argv[1:]
root = Path('/releases')
assert (root / 'paused').exists()
assert re.fullmatch(r'v[0-9]+\.[0-9]+\.[0-9]+', tag)
latest = root / 'latest.json'
def version(v):
    return tuple(map(int, v[1:].split('.')))
if latest.exists():
    old = json.loads(latest.read_text())
    if version(old['tag_name']) >= version(tag):
        if old.get('commit') == commit and old['tag_name'] == tag and (root / (tag+'.apk')).is_file():
            sys.stdin.buffer.read()
            sys.exit(0)
        raise ValueError('Rollback or duplicate version')
tmp = root / 'private.part'
h = hashlib.sha256()
with tmp.open('wb') as out:
    while chunk := sys.stdin.buffer.read(131072):
        if out.tell() + len(chunk) > 150 * 1024**2:
            raise ValueError('Oversize APK')
        h.update(chunk)
        out.write(chunk)
    out.flush()
    os.fsync(out.fileno())
if h.hexdigest() != digest or tmp.stat().st_size < 1:
    raise ValueError('Integrity check failed')
info = dict(tag_name=tag, size=tmp.stat().st_size, sha256=digest, commit=commit, version_code=int(code))
tmp.replace(root / (tag + '.apk'))
meta = root / 'private.json.part'
meta.write_text(json.dumps(info))
meta.replace(latest)
for f in sorted((x for x in root.glob('v*.apk') if re.fullmatch(r'v\d+\.\d+\.\d+',x.stem)), key=lambda p:version(p.stem), reverse=True)[3:]:
    f.unlink(missing_ok=True)
print('Published', tag)
