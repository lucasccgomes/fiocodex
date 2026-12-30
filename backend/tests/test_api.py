import os
import secrets
import unittest
from concurrent.futures import ThreadPoolExecutor
from uuid import uuid4

from fastapi.testclient import TestClient
from main import Proposal, app, db, init, propose, sha


class TestAPI(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        if os.getenv("PGDATABASE") != "fio_test":
            raise RuntimeError("Use apenas o banco fio_test")
        init()
        cls.http = TestClient(app)

    def setUp(self):
        code = secrets.token_urlsafe()
        with db() as c:
            c.execute("delete from attempts")
            c.execute(
                "insert into pairing values(%s,now()+interval '60 seconds')",
                (sha(code),),
            )
        body = {"name": "unit", "code": code}
        p = self.http.post("/v1/pair", json=body).json()
        self.headers = {"Authorization": "Bearer " + p["token"]}
        self.device = p["device_id"]
        self.assertEqual(self.http.post("/v1/pair", json=body).status_code, 401)
        r = self.post(
            "/v1/items",
            {
                "category": "LinkedIn",
                "subcategory": "Syncra Web",
                "model": "Codex",
                "body": "Ideia",
                "title": "Pauta",
            },
        )
        self.id = r.json()["id"]
        self.url = "/v1/items/" + self.id + "/decision"
        self.data = self.publish(2)

    def post(self, path, data):
        return self.http.post(path, json=data, headers=self.headers)

    def publish(self, v, media=None):
        with db() as c:
            digest = propose(
                c,
                self.id,
                Proposal(
                    body="Texto " + str(v),
                    target="perfil de teste",
                    action="publish",
                    media=media or [],
                ),
            )
        return {
            "request_id": str(uuid4()),
            "decision": "approve",
            "version": v,
            "digest": digest,
            "public_consent": True,
        }

    def test_alerts(self):
        self.assertEqual(self.http.get("/v1/alerts").status_code, 401)

        def pending():
            response = self.http.get("/v1/alerts", headers=self.headers)
            self.assertEqual(set(response.json()), {"pending"})
            return response.json()["pending"]

        key = self.id + ":2"
        self.assertIn(key, pending())
        with db() as c:
            c.execute(
                "update categories set muted=true where parent='LinkedIn' and name='Syncra Web'"
            )
        try:
            self.assertNotIn(key, pending())
        finally:
            with db() as c:
                c.execute(
                    "update categories set muted=false where parent='LinkedIn' and name='Syncra Web'"
                )
        self.assertIn(key, pending())
        self.post(self.url, {**self.data, "decision": "reject"})
        self.assertNotIn(key, pending())

    def test_security(self):
        for path in ("/v1/updates/latest", "/v1/updates/v1.2.3.apk"):
            self.assertEqual(self.http.get(path).status_code, 401)
        self.assertEqual(self.http.get("/v1/state").status_code, 401)
        state = self.http.get("/v1/state", headers=self.headers).json()
        self.assertNotIn("hash", state["devices"][0])
        self.assertEqual(len(state["models"]), 16)
        self.assertEqual(
            self.post(self.url, dict(self.data, public_consent=False)).status_code, 403
        )
        self.assertEqual(
            self.post(self.url, dict(self.data, digest="0" * 64)).status_code, 409
        )
        self.assertEqual(
            self.http.delete(
                "/v1/devices/" + self.device, headers=self.headers
            ).status_code,
            200,
        )
        self.assertEqual(self.post(self.url, self.data).status_code, 401)

    def test_revise(self):
        rev = dict(self.data, decision="revise")
        self.assertEqual(self.post(self.url, rev).status_code, 422)
        self.assertEqual(
            self.post(self.url, dict(rev, comment="Resumir")).status_code, 200
        )
        newer = self.publish(3)
        self.assertEqual(
            self.post(self.url, dict(self.data, request_id=str(uuid4()))).status_code,
            409,
        )
        self.assertEqual(self.post(self.url, newer).status_code, 200)
        self.assertTrue(self.post(self.url, newer).json()["replay"])

    def test_concurrent(self):
        with ThreadPoolExecutor(4) as pool:
            statuses = list(
                pool.map(
                    lambda i: (
                        self.post(
                            self.url, dict(self.data, request_id=str(uuid4()))
                        ).status_code
                    ),
                    range(4),
                )
            )
        self.assertEqual(sorted(statuses), [200, 409, 409, 409])
        with db() as c:
            self.assertEqual(
                c.execute(
                    "select count(*) n from jobs where item_id=%s and kind='approve'",
                    (self.id,),
                ).fetchone()["n"],
                1,
            )

    def test_reject(self):
        self.assertEqual(
            self.post(self.url, dict(self.data, decision="reject")).status_code, 200
        )
        with db() as c:
            self.assertFalse(
                c.execute(
                    "select 1 from jobs where item_id=%s and status='queued'",
                    (self.id,),
                ).fetchone()
            )

    def test_private_images(self):
        from main import store_image

        data = b"\x89PNG\r\n\x1a\nexample"
        with db() as c:
            ref = store_image(c, data)
        path = "/v1/images/" + ref.split(":")[-1]
        self.assertEqual(self.http.get(path).status_code, 401)
        self.assertEqual(self.http.get(path, headers=self.headers).content, data)
        missing = "fio:sha256:" + "0" * 64
        self.assertEqual(
            self.post(self.url, self.publish(3, [missing])).status_code, 404
        )
        self.assertEqual(self.post(self.url, self.publish(4, [ref])).status_code, 200)

    def test_dry_run(self):
        from preview import submit
        import base64

        with db() as c:
            result = submit(
                c,
                dict(
                    reference=str(uuid4()),
                    subcategory="Dia a Dia",
                    title="Teste",
                    body="Texto",
                    target="TESTE · Sem publicação",
                    images=[base64.b64encode(b"\xff\xd8\xffexample").decode()],
                ),
            )
        payload = dict(self.data, digest=result["digest"])
        url = "/v1/items/" + result["id"] + "/decision"
        self.assertEqual(self.post(url, payload).status_code, 409)

    def test_approval_per_thread(self):
        from delivery import run

        prefix = "FC-" + uuid4().hex[:20] + "-"
        other = "FC-" + uuid4().hex[:20] + "-"
        with db() as c:
            c.execute("update config set paused=false")
            data = dict(
                op="send",
                kind="approval",
                title="Revisar mudança",
                project="Exemplo",
                target="Ambiente de teste",
                body="Aplicar uma alteração",
            )
            result = run(c, dict(data, ref=prefix + "mudanca"))
            second = run(c, dict(data, ref=other + "mudanca", kind="publication"))
            self.assertNotEqual(result["digest"], second["digest"])
            rows = run(c, dict(op="thread", prefix=prefix))
            self.assertEqual([r["ref"] for r in rows], ["mudanca"])
            self.assertEqual(rows[0]["digest"], result["digest"])
            ids = [
                c.execute(
                    "select item_id from deliveries where ref=%s", (ref + "mudanca",)
                ).fetchone()["item_id"]
                for ref in [prefix, other]
            ]
        for ix, expected in enumerate([200, 403]):
            response = self.post(
                f"/v1/items/{ids[ix]}/decision",
                dict(
                    self.data,
                    request_id=str(uuid4()),
                    public_consent=False,
                    digest=[result, second][ix]["digest"],
                ),
            )
            self.assertEqual(response.status_code, expected)
        with db() as c:
            with self.assertRaises(ValueError):
                run(
                    c,
                    dict(op="reserve", ref=other + "mudanca", digest=result["digest"]),
                )
            request = dict(
                op="reserve", ref=prefix + "mudanca", digest=result["digest"]
            )
            import continuation

            ready = dict(request, op="ready")
            self.assertFalse(run(c, ready)["ready"])
            c.execute("update config set paused=true")
            self.assertIsNone(continuation.claim(c))
            c.execute("update config set paused=false")
            work = continuation.claim(c)
            self.assertEqual(work["id"], ids[0])
            self.assertEqual(work["messages"], [])
            self.assertIsNone(continuation.claim(c))
            continuation.finish(c, work["id"], work["version"], dict(body="Rascunho"))
            self.assertTrue(run(c, ready)["ready"])
            self.assertFalse(run(c, dict(ready, digest=second["digest"]))["ready"])
            self.assertEqual(
                run(c, dict(request, op="read"))["server_output"], "Rascunho"
            )
            self.assertTrue(run(c, dict(request, op="wake"))["ready"])
            self.assertFalse(run(c, dict(request, op="wake"))["ready"])
            self.assertTrue(run(c, request)["reserved"])
            with self.assertRaises(ValueError):
                run(c, request)

    def test_delivery(self):
        from delivery import run, setup

        ref = "OP-" + str(uuid4())
        send = dict(
            op="send", ref=ref, kind="project", title="Exemplo", body="Uma proposta"
        )
        with db() as c:
            setup(c)
            c.execute("update config set paused=false")
            r = run(c, send)
            i = c.execute(
                "select item_id from deliveries where ref=%s", (ref,)
            ).fetchone()["item_id"]
            with self.assertRaises(ValueError):
                run(c, send)
            with self.assertRaises(ValueError):
                run(c, dict(op="reserve", ref=ref, digest=r["digest"]))
        url = f"/v1/items/{i}/decision"
        self.assertEqual(
            self.post(
                url,
                dict(
                    self.data, digest=r["digest"], decision="revise", comment="Resumir"
                ),
            ).status_code,
            200,
        )
        with db() as c:
            self.assertFalse(
                c.execute(
                    "select 1 from jobs where item_id=%s and status='queued'", (i,)
                ).fetchone()
            )
            r2 = run(c, dict(send, body="Resumo", previous=r["digest"]))
        decision = dict(
            self.data, version=3, digest=r2["digest"], request_id=str(uuid4())
        )
        self.assertEqual(self.post(url, decision).status_code, 200)
        with db() as c:
            with self.assertRaises(ValueError):
                run(c, dict(op="reserve", ref=ref, digest=r["digest"]))
            args = dict(op="reserve", ref=ref, digest=r2["digest"])
            self.assertEqual(run(c, dict(args, op="read"))["content"]["body"], "Resumo")
            self.assertTrue(run(c, args)["reserved"])
            with self.assertRaises(ValueError):
                run(c, args)
            self.assertTrue(run(c, dict(args, op="complete", result="OK"))["done"])

    def test_direct_chat(self):
        from queue_ops import claim, finish
        from delivery import setup

        with db() as c:
            setup(c)
            c.execute("update config set paused=false")
            c.execute("update jobs set status='done' where status='queued'")
        i = self.post(
            "/v1/items",
            dict(
                category="Conversas",
                subcategory="Codex",
                title="Dúvida",
                body="Olá",
                model="Codex",
            ),
        ).json()["id"]
        url = f"/v1/items/{i}/messages"
        self.assertEqual(self.post(url, {"body": "cedo"}).status_code, 409)
        with db() as c:
            finish(c, claim(c)["id"], {"body": "Oi!"})
        self.assertEqual(self.post(url, {"body": "Outra dúvida"}).status_code, 200)
        with db() as c:
            task = claim(c)
            self.assertEqual(task["messages"][-1]["body"], "Outra dúvida")
            finish(c, task["id"], {"body": "Resposta"})
            self.assertEqual(
                c.execute("select status from items where id=%s", (i,)).fetchone()[
                    "status"
                ],
                "done",
            )

    def test_delivery_cancel_and_expire(self):
        from delivery import run, setup

        with db() as c:
            setup(c)
            for kind in ("reminder", "profile", "project"):
                ref = str(uuid4())
                r = run(
                    c,
                    dict(op="send", ref=ref, title="Exemplo", kind=kind, body="Texto"),
                )
                self.assertEqual(r["status"], "pending")
                if kind == "profile":
                    c.execute(
                        "update deliveries set starts=now()-interval '2 days',expires=now()-interval '1 day' where ref=%s",
                        (ref,),
                    )
                    self.assertEqual(
                        run(c, dict(op="status", ref=ref))["status"], "expired"
                    )
            i = c.execute(
                "select item_id from deliveries where ref=%s", (ref,)
            ).fetchone()["item_id"]
        self.assertEqual(
            self.post(f"/v1/items/{i}/messages", dict(body="CANCELAR")).status_code, 200
        )
        with db() as c:
            self.assertEqual(run(c, dict(op="status", ref=ref))["status"], "cancelled")
            with self.assertRaises(ValueError):
                run(c, dict(op="reserve", ref=ref, digest=r["digest"]))

    def test_daily_deadline(self):
        from delivery import run, setup
        import datetime as dt
        from unittest.mock import patch

        clock = dt.datetime(2032, 2, 1, 9, tzinfo=dt.UTC)
        with db() as c:
            setup(c)
            with patch("delivery.dt.datetime", wraps=dt.datetime) as fake:
                fake.now.return_value = clock
                for hour in ("09", "13", "19"):
                    ref = "LI-2032-02-01-" + hour
                    r = run(
                        c,
                        dict(
                            op="send", ref=ref, kind="daily", title="Post", body="Texto"
                        ),
                    )
                    self.assertEqual(r["starts"].astimezone(dt.UTC).hour, int(hour) + 3)
                    with self.assertRaises(ValueError):
                        run(c, dict(op="reserve", ref=ref, digest=r["digest"]))
            c.rollback()

    def test_media(self):
        self.assertEqual(
            self.post(
                self.url, self.publish(3, ["https://example.org/file"])
            ).status_code,
            409,
        )

    def test_expired(self):
        code = secrets.token_urlsafe()
        with db() as c:
            c.execute(
                "insert into pairing values(%s,now()-interval '1 second')", (sha(code),)
            )
        self.assertEqual(
            self.post("/v1/pair", {"name": "test", "code": code}).status_code, 401
        )

    def test_change(self):
        with self.http.websocket_connect("/v1/events", headers=self.headers) as ws:
            self.assertEqual(self.post("/v1/pause", {"paused": True}).status_code, 200)
            self.assertEqual(ws.receive_json(), {"type": "refresh"})

    def test_server_meter(self):
        from panel import Snapshot, update
        from main import usage

        with db() as c:
            data = Snapshot(
                quotas={"OpenRouter": (7.5, None)}, day="2026-01-01", account=(75, 1000)
            )
            update(c, data)
            rows = usage(c)
            router = next(m for m in rows if m["name"] == "OpenRouter")
            self.assertEqual((router["free_used"], router["free_limit"]), (75, 1000))
            self.assertEqual(sum(m["provider"] == "OpenRouter" for m in rows), 11)
            self.assertIsNone(router["provider"])
            c.rollback()

    def test_panel(self):
        from panel import Snapshot, update
        from main import usage

        with db() as c:
            data = Snapshot(
                quotas={"Claude": (100, None), "OpenRouter": (0.5, None)},
                day="2026-01-01",
                counts=(1, 2),
            )
            update(c, data)
            models = {m["name"]: m for m in usage(c)}
            self.assertEqual(models["Claude"]["quota_percent"], 100)
            self.assertIsNone(models["Claude"]["calls_today"])
            self.assertEqual(models["Opus"]["status"], "exhausted")
            self.assertEqual(models["OpenRouter"]["quota_percent"], 0.5)
            c.execute("update panel_quotas set updated_at=now()-interval '4 minutes'")
            self.assertIsNone(
                next(m for m in usage(c) if m["name"] == "Claude")["quota_percent"]
            )
            c.rollback()

    def test_measured_totals(self):
        with db() as c:
            c.execute("delete from router_totals")
            c.execute(
                "insert into router_totals values((now() at time zone 'America/Sao_Paulo')::date,3,75)"
            )
        items = self.http.get("/v1/state", headers=self.headers).json()["models"]
        router = next(m for m in items if m["name"] == "OpenRouter")
        self.assertEqual((router["calls_today"], router["tokens_month"]), (3, 75))
        self.assertIsNone(router["quota_percent"])

    def test_draft_worker(self):
        from queue_ops import claim, finish

        with db() as c:
            c.execute("update config set paused=true")
            self.assertIsNone(claim(c))
            c.execute("update jobs set status='done' where status='queued'")
        item = self.post(
            "/v1/items",
            {
                "category": "LinkedIn",
                "subcategory": "Dia a Dia",
                "model": "Codex",
                "body": "Ideia",
                "title": "Pauta",
            },
        ).json()["id"]
        with db() as c:
            c.execute("update config set paused=false")
            task = claim(c)
            self.assertEqual(str(task["item_id"]), item)
            self.assertIsNone(claim(c))
            finish(c, task["id"], {"body": "Rascunho", "tokens": 123})
            self.assertIsNone(claim(c))
            with self.assertRaises(ValueError):
                finish(c, task["id"], {"body": "Outro"})
            version = c.execute(
                "select status,version from items where id=%s", (item,)
            ).fetchone()
            self.assertEqual(version, {"status": "pending", "version": 2})
            c.execute("update config set paused=true")

    def test_revision_worker_alert_and_approval(self):
        from queue_ops import claim, finish

        def pending():
            return self.http.get("/v1/alerts", headers=self.headers).json()["pending"]

        with db() as c:
            c.execute("update config set paused=false")
            c.execute("update jobs set status='done' where status='queued'")
        self.assertIn(self.id + ":2", pending())
        rev = dict(self.data, decision="revise", comment="Encurtar o texto")
        self.assertEqual(self.post(self.url, rev).status_code, 200)
        self.assertNotIn(self.id + ":2", pending())
        with db() as c:
            job = claim(c)
            self.assertEqual(str(job["item_id"]), self.id)
            self.assertEqual(job["messages"][-1]["body"], rev["comment"])
            finish(c, job["id"], {"body": "Texto curto", "tokens": 5})
        self.assertIn(self.id + ":3", pending())
        state = self.http.get("/v1/state", headers=self.headers).json()
        item = next(row for row in state["items"] if row["id"] == self.id)
        self.assertEqual(item["body"], "Texto curto")
        final = dict(
            self.data, request_id=str(uuid4()), version=3, digest=item["digest"]
        )
        self.assertEqual(
            self.post(self.url, dict(final, public_consent=False)).status_code, 403
        )
        self.assertEqual(self.post(self.url, final).status_code, 200)
        self.assertTrue(self.post(self.url, final).json()["replay"])
        self.assertNotIn(self.id + ":3", pending())
        with db() as c:
            self.assertIsNone(claim(c))
            c.execute("update config set paused=true")

    def test_failure_comment_is_not_a_public_action(self):
        from failure_reviews import operate
        ref = "INFO-" + uuid4().hex
        with db() as c:
            c.execute("update config set paused=false")
            c.execute("update items set category='Automações',subcategory='Falhas' where id=%s", (self.id,))
            c.execute("insert into deliveries(ref,item_id,kind,starts,expires) values(%s,%s,'notice',now(),now()+interval '1 day')", (ref,self.id))
        url = f"/v1/items/{self.id}/messages"
        for body in ["Gemini e nova tentativa", "gemini e nova tentativa"]:
            self.assertEqual(self.post(url, {"body":body}).status_code, 200)
        self.assertEqual(self.post(self.url, dict(self.data, comment=body)).status_code, 409)
        with db() as c:
            rows = [r for r in operate(c, {"op":"list"}) if r["ref"] == ref]
            self.assertEqual(len(rows), 1)
            row = dict(rows[0], id=str(rows[0]["id"]))
            self.assertEqual(row["intent"],"retry_gemini")
            self.assertFalse(operate(c, dict(row,op="claim",ref="other")))
            c.execute("update config set paused=true")
            self.assertFalse(operate(c, dict(row,op="claim")))
            c.execute("update config set paused=false")
            self.assertTrue(operate(c, dict(row,op="claim"))["claimed"])
            self.assertFalse(operate(c, dict(row,op="claim")))
            self.assertIn("comment",operate(c, dict(row,op="read")))
            self.assertTrue(operate(c, dict(row,op="finish",result="Analisado")))
            self.assertFalse(operate(c, dict(row,op="finish",result="Repetição")))
            self.assertIsNone(c.execute("select reserved_at from deliveries where ref=%s",(ref,)).fetchone()["reserved_at"])
            self.assertFalse(c.execute("select 1 from continuations where item_id=%s",(self.id,)).fetchone())

    def test_notice_lifecycle_never_authorizes(self):
        path = f"/v1/items/{self.id}/notice/"
        self.assertEqual(self.post(path + "read", {}).status_code, 404)
        with db() as c:
            c.execute("insert into deliveries(ref,item_id,kind,starts,expires) values(%s,%s,'notice',now(),now()+interval '1 day')", ("INFO-"+uuid4().hex,self.id))
        self.assertEqual(self.post(self.url, self.data).status_code, 409)
        for op, archived, resolved in [
            ("read", False, False), ("resolve", False, True),
            ("archive", True, True), ("read", True, True), ("reopen", False, False)
        ]:
            self.assertEqual(self.post(path + op, {}).status_code, 200)
            state = self.http.get("/v1/state", headers=self.headers).json()
            item = next(i for i in state["items"] if i["id"] == self.id)
            self.assertTrue(item["notice"] and item["seen"])
            self.assertEqual((item["archived"], item["resolved"]), (archived, resolved))
            self.assertNotIn(self.id+":2", self.http.get("/v1/alerts", headers=self.headers).json()["pending"])
        with db() as c:
            for table in ("decisions", "jobs", "continuations"):
                self.assertFalse(c.execute(f"select 1 from {table} where item_id=%s and version=2",(self.id,)).fetchone())

    def test_cancel_diagnostic_and_ignore_other_comments(self):
        url = f"/v1/items/{self.id}/messages"
        self.post(url, {"body":"teste"})
        with db() as c:
            self.assertIsNone(c.execute("select 1 from failure_reviews where notice=%s",(self.id,)).fetchone())
            c.execute("update items set category='Automações',subcategory='Falhas' where id=%s", (self.id,))
            c.execute("insert into deliveries(ref,item_id,kind,starts,expires) values(%s,%s,'notice',now(),now()+interval '1 day')", ("INFO-"+uuid4().hex,self.id))
        self.post(url, {"body":"Não tente novamente"})
        self.post(url, {"body":"cancelar"})
        with db() as c:
            r=c.execute("select intent,cancelled from failure_reviews where notice=%s",(self.id,)).fetchone()
            self.assertEqual(r,dict(intent="diagnose",cancelled=True))

    def test_expired_daily_requires_distinct_fresh_consent(self):
        import datetime as dt
        from delivery import run, setup
        from retry_window import ZONE
        self.assertEqual(self.post(self.url,self.data).status_code,200)
        start=(dt.datetime.now(ZONE)+dt.timedelta(hours=1)).replace(second=0,microsecond=0)
        end=start+dt.timedelta(minutes=30)
        ref="FC-"+uuid4().hex[:20]+f"-retry-20250515-09-{start:%Y%m%d-%H%M}"
        send=dict(op="send",ref=ref,kind="publication",project="LinkedIn",title="Reagendamento",
                  body="Texto 2",target=f"LinkedIn · Perfil pessoal público · {start:%d/%m/%Y %H:%M} até {end:%d/%m/%Y %H:%M} BRT")
        with db() as c:
            setup(c)
            c.execute("update config set paused=false")
            c.execute("insert into deliveries(ref,item_id,kind,starts,expires) values('LI-2025-05-15-09',%s,'daily',now()-interval '2 hours',now()-interval '1 hour')",(self.id,))
            for change in [dict(body="Outro"),dict(target="Outro")]:
                with self.assertRaises(ValueError):
                    run(c,dict(send,**change))
            c.execute("update deliveries set reserved_at=now() where item_id=%s",(self.id,))
            with self.assertRaises(ValueError):
                run(c,send)
            c.execute("update deliveries set reserved_at=null where item_id=%s",(self.id,))
            r=run(c,send)
            self.assertEqual(r["status"],"pending")
            self.assertEqual(r["expires"],end)
            self.assertNotEqual(r["digest"],self.data["digest"])
            with self.assertRaises(ValueError):
                run(c,dict(op="reserve",ref=ref,digest=r["digest"]))
            with self.assertRaises(ValueError):
                run(c,dict(send,ref="FC-"+uuid4().hex[:20]+ref[23:]))
            c.rollback()
