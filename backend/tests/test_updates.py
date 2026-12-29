import hashlib
import io
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from fastapi.testclient import TestClient
from main import app, session
from mirror import sync


class Mirror(unittest.TestCase):
    def test_delivery(self):
        data = b"fixture"
        meta = dict(tag_name="v1.2.3", size=len(data), sha256=hashlib.sha256(data).hexdigest())

        def get(url):
            return io.BytesIO(data if url.endswith(".apk") else json.dumps(meta).encode())

        with tempfile.TemporaryDirectory() as tmp, patch("main.RELEASES", Path(tmp)):
            root = Path(tmp)
            sync(root, get)
            client = TestClient(app)
            app.dependency_overrides[session] = lambda: (None, None)
            try:
                self.assertEqual(client.get("/v1/updates/latest").json(), meta)
                self.assertEqual(client.get("/v1/updates/v1.2.3.apk").content, data)
                self.assertEqual(client.get("/v1/updates/latest.json.apk").status_code, 404)
                for bad in ("v0.1.0", "../evil", "v2.0.0"):
                    meta.update(tag_name=bad, sha256="0"*64)
                    with self.assertRaises(ValueError):
                        sync(root, get)
                    self.assertEqual(client.get("/v1/updates/latest").json()["tag_name"], "v1.2.3")
            finally:
                app.dependency_overrides.pop(session)

    def test_bad_metadata_preserves_last_release(self):
        payload = b"fixture"
        valid = dict(tag_name="v1.0.0", size=len(payload), sha256=hashlib.sha256(payload).hexdigest())
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            sync(root, lambda url: io.BytesIO(payload if url.endswith(".apk") else json.dumps(valid).encode()))
            manifest = root / "latest.json"
            before = manifest.read_bytes()
            for overrides in ({"size": True}, {"size": 0}, {"size": 2**30}, {"sha256": "invalid"}):
                bad = dict(valid, tag_name="v1.0.1", **overrides)
                with self.subTest(overrides=overrides), self.assertRaises(ValueError):
                    sync(root, lambda url: io.BytesIO(json.dumps(bad).encode()))
                self.assertEqual(manifest.read_bytes(), before)
                self.assertFalse((root / "v1.0.1.apk").exists())
            with self.assertRaises(ValueError):
                sync(root, lambda url: io.BytesIO(b" " * 4097))
            self.assertEqual(manifest.read_bytes(), before)
