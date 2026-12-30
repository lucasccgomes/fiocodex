import unittest
from tasks import project


class AgendaTest(unittest.TestCase):
    def test_execution_does_not_follow_approval(self):
        t = dict(
            at=1000, expires=2800, publication=True, approval="possible", name="post"
        )
        d = dict(
            item_id="1", status="approved", result=None, reserved_at=None, title="post"
        )

        def state(now, offline=False):
            return project(t, d, now, offline, False)["state"]

        self.assertEqual(state(900), "scheduled")
        self.assertEqual(state(1100, True), "waiting")
        self.assertEqual(state(2900), "expired")
        d["status"] = "pending"
        self.assertEqual(state(1100), "skipped")
        d.update(status="approved", reserved_at=1010)
        self.assertEqual(state(2900), "uncertain")
        d["result"] = "confirmed"
        self.assertEqual(state(2900, True), "completed")

    def test_non_publication(self):
        t = dict(at=100, expires=2000, approval="possible", name="task")

        def state():
            return project(t, None, 200, False, False)["state"]

        self.assertEqual(state(), "due")
        t["running"] = 120
        self.assertEqual(state(), "running")
        t["failed"] = True
        self.assertEqual(state(), "failed")
        del t["failed"]
        t["done"] = True
        self.assertEqual(state(), "completed")

    def test_merge(self):
        import tempfile, json, time
        from pathlib import Path
        from unittest.mock import patch
        import tasks

        now = int(time.time())

        class DB:
            def execute(self, *args):
                if "from delivery_retries r join deliveries d" in args[0]:
                    return []
                return [
                    dict(
                        at=now + 3600,
                        item_id="one",
                        status="approved",
                        result=None,
                        reserved_at=None,
                        title="Example",
                    )
                ]

        with tempfile.TemporaryDirectory() as root, patch.object(
            tasks, "FILE", Path(root) / "tasks.json"
        ):
            self.assertFalse(tasks.agenda(DB(), False)["scheduleOnline"])
            posts = [
                dict(
                    name="Post",
                    at=now + i * 3600,
                    expires=now + i * 3600 + 1800,
                    publication=True,
                    approval="possible",
                )
                for i in (1, 2)
            ]
            tasks.FILE.write_text(json.dumps(dict(tasks=posts, beat=now, updated=now)))
            rows = tasks.agenda(DB(), False)["tasks"]
            self.assertEqual([r["approval"] for r in rows], ["approved", "required"])
            self.assertEqual([r["state"] for r in rows], ["scheduled", "scheduled"])
            self.assertEqual(rows[0]["itemId"], "one")

    def test_recovery_and_technical_reason(self):
        task = dict(at=100, expires=200, publication=True, failed=True, failure="Editor indisponível")
        delivery = dict(item_id="a", result=None, reserved_at=None, title="Test", status="expired")
        self.assertEqual(project(task, delivery, 300, False, False)["reason"], task["failure"])
        delivery["recovered"] = True
        row = project(task, delivery, 300, False, False)
        self.assertEqual((row["state"], row["approval"]), ("completed", "approved"))


class TaskDetailsTest(unittest.TestCase):
    def test_result_only_after_confirmation(self):
        from task_details import details
        d = dict(item_id='item', result='Confirmada https://www.linkedin.com/posts/exemplo_123?tracking=1')
        t = dict(at=5,publication=True)
        self.assertFalse(details(t,d,'uncertain')['publishedUrl'])
        self.assertEqual(details(t,d,'completed')['publishedUrl'],'https://www.linkedin.com/posts/exemplo_123')
        self.assertFalse(details(dict(at=5),d,'completed')['publishedUrl'])

    def test_reject_unrelated_links(self):
        from task_details import post_url
        for url in ['https://linkedin.com.example.org/posts/text','https://linkedin.com@site.org/posts/text','https://linkedin.com/in/person','https://linkedin.com:123/posts/x']:
            self.assertFalse(post_url(url))

    def test_details_do_not_guess_missing_history(self):
        from task_details import details
        t=dict(at=5, name="Nova rotina", prompt="private", outcome="Resultado")
        row=details(t,None,"completed")
        self.assertIsNone(row["startedAt"])
        self.assertIsNone(row["finishedAt"])
        self.assertEqual(row["summary"],"")
        self.assertNotIn("private",str(row))
        self.assertEqual(row["result"],"Resultado")
        self.assertNotEqual(row['occurrenceId'],details(dict(t,at=6),None,"completed")['occurrenceId'])
