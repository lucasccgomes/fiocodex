"""Operações exclusivas do operador local."""

import argparse
import json
import secrets
import sys
from urllib.parse import urlsplit
from uuid import UUID

import qrcode
from main import MODELS, Proposal, db, log, propose, sha


def main():
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="action", required=True)
    commands.add_parser("pair").add_argument("url")
    commands.add_parser("propose").add_argument("item_id", type=UUID)
    commands.add_parser("usage").add_argument("model", choices=MODELS)
    commands.add_parser("revoke").add_argument("device", type=UUID)
    commands.add_parser("router-totals")
    args = parser.parse_args()
    with db() as c:
        if args.action == "router-totals":
            for day, calls, tokens in json.load(sys.stdin):
                c.execute(
                    """insert into router_totals values (%s,%s,%s)
                on conflict(day) do update set calls=excluded.calls,tokens=excluded.tokens""",
                    (day, calls, tokens),
                )
            log(c, "usage")
        elif args.action == "pair":
            parsed = urlsplit(args.url)
            if (
                not sys.stdout.isatty()
                or parsed.scheme != "https"
                or not parsed.hostname
                or parsed.username
                or parsed.path not in ("", "/")
                or parsed.query
                or parsed.fragment
            ):
                parser.error("Use um terminal privado e origem HTTPS")
            code = secrets.token_urlsafe(24)
            c.execute("delete from pairing")
            c.execute(
                "insert into pairing values (%s,now()+interval '5 min')", (sha(code),)
            )
            c.commit()
            qr = qrcode.QRCode(border=2)
            qr.add_data(json.dumps({"url": args.url.rstrip("/"), "code": code}))
            qr.print_ascii(invert=True)
            print("Uso único, 5 minutos", code)
        elif args.action == "propose":
            print(
                propose(c, args.item_id, Proposal.model_validate_json(sys.stdin.read()))
            )
        elif args.action == "revoke":
            c.execute("update devices set revoked=true where id=%s", (args.device,))
            log(c, "revoked")
        elif args.action == "usage":
            data = json.load(sys.stdin)
            if "project" in data:
                c.execute(
                    "insert into usage(model,project,tokens) values(%s,%s,%s)",
                    (args.model, data["project"], data.get("tokens")),
                )
            if "status" in data:
                c.execute(
                    """insert into providers(model,status,quota_percent,reset_at) values(%s,%s,%s,%s)
                on conflict(model) do update set status=excluded.status,quota_percent=excluded.quota_percent,
                reset_at=excluded.reset_at,updated_at=now()""",
                    (
                        args.model,
                        data["status"],
                        data.get("quota_percent"),
                        data.get("reset_at"),
                    ),
                )
            log(c, "usage")


if __name__ == "__main__":
    main()
