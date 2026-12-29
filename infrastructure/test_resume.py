import hashlib
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import AsyncMock, patch
from uuid import uuid4

import resume


class TestResume(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        thread = str(uuid4())
        prefix = "FC-" + hashlib.sha256(thread.encode()).hexdigest()[:20] + "-"
        self.entry = dict(thread=thread, ref=prefix + "tarefa", digest="b" * 64)
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.path = Path(temp.name) / (self.entry["digest"] + ".json")
        self.path.write_text(json.dumps(self.entry))
        self.path.chmod(0o600)

    async def test_wrong_origin(self):
        with self.assertRaises(ValueError):
            resume.validate(dict(self.entry, thread=str(uuid4())))

    async def test_offline_then_once(self):
        with patch.object(
            resume, "deliver", new=AsyncMock(return_value=True)
        ) as deliver:
            with patch.object(resume, "exchange", side_effect=TimeoutError):
                with self.assertRaises(TimeoutError):
                    await resume.check(self.path)
            deliver.assert_not_called()
            self.assertTrue(self.path.exists())
            with patch.object(
                resume,
                "exchange",
                return_value=dict(ready=True, digest=self.entry["digest"]),
            ):
                await resume.check(self.path)
            deliver.assert_awaited_once()
            self.assertTrue(self.path.with_suffix(".sent").exists())

    async def test_cancel_or_version_change(self):
        with patch.object(resume, "deliver", new=AsyncMock()) as deliver:
            with patch.object(
                resume, "exchange", return_value=dict(ready=True, digest="a" * 64)
            ):
                await resume.check(self.path)
            with patch.object(
                resume, "exchange", return_value=dict(ready=False, closed=True)
            ):
                await resume.check(self.path)
            deliver.assert_not_called()
            self.assertTrue(self.path.with_suffix(".closed").exists())
