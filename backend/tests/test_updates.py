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
