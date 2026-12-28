"""Captura só o consumo da janela primária via app-server em stdio."""

import datetime
import json
import signal
import subprocess
import sys


def read(proc, request_id, method, params):
    proc.stdin.write(
        json.dumps({"id": request_id, "method": method, "params": params}) + "\n"
    )
    proc.stdin.flush()
    for line in proc.stdout:
        message = json.loads(line)
        if message.get("id") == request_id:
            if "error" in message:
                raise RuntimeError("Consulta indisponível")
            return message["result"]
    raise RuntimeError("Conexão encerrada")


def collect():
    if not sys.argv[1:]:
        raise RuntimeError("Informe o comando do Codex")
    proc = subprocess.Popen(
        [*sys.argv[1:], "app-server", "--listen", "stdio://"],
        text=True,
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        stderr=subprocess.DEVNULL,
    )
    try:
        signal.alarm(25)
        read(
            proc,
            1,
            "initialize",
            {
                "clientInfo": {
                    "name": "fiocodex",
                    "title": "FioCodex",
                    "version": "0.1.0",
                }
            },
        )
        proc.stdin.write('{"method":"initialized","params":{}}\n')
        limits = read(proc, 2, "account/rateLimits/read", {})["rateLimits"]
        window = limits["primary"]
        used = float(window["usedPercent"])
        if not 0 <= used <= 100:
            raise ValueError()
        reset = datetime.datetime.fromtimestamp(window["resetsAt"], datetime.UTC)
        status = (
            "exhausted"
            if any(
                (limits.get(k) or {}).get("usedPercent", 0) >= 100
                for k in ["primary", "secondary"]
            )
            else "available"
        )
        print(
            json.dumps(
                {"status": status, "quota_percent": used, "reset_at": reset.isoformat()}
            )
        )
    finally:
        signal.alarm(0)
        proc.stdin.close()
        try:
            proc.wait(timeout=2)
        except subprocess.TimeoutExpired:
            proc.terminate()


if __name__ == "__main__":
    try:
        collect()
    except (RuntimeError, ValueError, KeyError, TypeError, OSError, OverflowError):
        sys.exit("Não foi possível medir a janela primária do Codex.")
