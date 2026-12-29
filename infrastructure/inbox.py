"""Local operator CLI for FioCodex. All content travels via stdin over SSH."""

import argparse
import base64
import hashlib
import json
import os
import re
from uuid import UUID
from pathlib import Path
import subprocess
import sys


PENDING = Path.home() / ".local/state/fiocodex/resume"


def register(ref, digest):
    if not re.fullmatch("[a-f0-9]{64}", digest):
        raise ValueError("Digest inválido")
    PENDING.mkdir(mode=0o700, parents=True, exist_ok=True)
    entry = dict(
        ref=ref, digest=digest, thread=str(UUID(os.environ["CODEX_THREAD_ID"]))
    )
    tmp = PENDING / (digest + "." + str(os.getpid()) + ".tmp")
    with tmp.open("x") as f:
        json.dump(entry, f)
    tmp.replace(PENDING / (digest + ".json"))


def exchange(data):
    response = subprocess.run(
        [
            "ssh",
            "-T",
            "-o",
            "BatchMode=yes",
            os.environ["FIO_HOST"],
            "cd ~/projetos/fiocodex && docker compose exec -T api python -B delivery.py",
        ],
        input=json.dumps(data),
        text=True,
        capture_output=True,
        timeout=100,
    )
    if response.returncode:
        raise SystemExit(
            "Operação bloqueada ou incerta. Confira status antes de prosseguir."
        )
    return json.loads(response.stdout)


def thread_prefix():
    thread = str(UUID(os.environ["CODEX_THREAD_ID"]))
    return "FC-" + hashlib.sha256(thread.encode()).hexdigest()[:20] + "-"


def main():
    os.umask(0o077)
    p = argparse.ArgumentParser()
    p.add_argument(
        "op", choices=["status", "send", "read", "reserve", "complete", "list"]
    )
    p.add_argument("ref", nargs="?")
    p.add_argument("digest", nargs="?")
    p.add_argument("--result")
    a = p.parse_args()
    data = vars(a)
    scoped = os.environ.get("FIO_SCOPED") == "1"
    if scoped:
        prefix = thread_prefix()
        if a.op == "list":
            data.update(op="thread", prefix=prefix)
        else:
            if not a.ref or not re.fullmatch(r"[A-Za-z0-9_-]{1,55}", a.ref):
                p.error("Use uma referência curta e estável.")
            data["ref"] = prefix + a.ref
    elif a.op == "list":
        data["kind"] = a.ref
    if a.op == "send":
        doc = json.load(sys.stdin)
        if scoped:
            doc.setdefault("kind", "approval")
            if doc["kind"] not in ("approval", "publication"):
                p.error("Tipo inválido para o chat")
            data.update(project=doc["project"], target=doc["target"])
        data.update(
            kind=doc["kind"],
            title=doc["title"],
            body=doc["body"],
            previous=doc.get("previous"),
            images=[],
        )
        for file in doc.get("images", []):
            path = Path(file)
            if (
                not path.is_absolute()
                or path.is_symlink()
                or path.stat().st_size > 8388608
            ):
                raise ValueError("Imagem inválida")
            data["images"].append(base64.b64encode(path.read_bytes()).decode())
    result = exchange(data)
    if scoped and a.op == "send" and result.get("status") == "pending":
        register(data["ref"], result["digest"])
    if a.op == "read" and "images" in result:
        folder = Path.home() / ".local/state/fiocodex" / a.digest
        folder.mkdir(parents=True, exist_ok=True)
        paths = []
        for index, (ref, encoded) in enumerate(
            zip(result["content"]["media"], result.pop("images"), strict=True)
        ):
            image = base64.b64decode(encoded, validate=True)
            if "fio:sha256:" + hashlib.sha256(image).hexdigest() != ref:
                raise ValueError("Anexo divergente")
            suffix = ".png" if image.startswith(b"\x89PNG") else ".jpg"
            path = folder / (str(index) + suffix)
            if not path.exists():
                with path.open("xb") as f:
                    f.write(image)
            if path.is_symlink() or path.read_bytes() != image:
                raise ValueError("Arquivo alterado")
            paths.append(str(path))
        result["files"] = paths
    print(json.dumps(result, ensure_ascii=False))


if __name__ == "__main__":
    main()
