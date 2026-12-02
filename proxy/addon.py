"""mitmproxy adapter for the synthetic POLAR lab. No production hosts."""

import json
from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import urlsplit

from mitmproxy import http

from lab_app import LabApplication, PREVIEW_HOST
from lab_match import FORMATS


class LabAddon:
    def __init__(self):
        fixtures = Path(__file__).with_name("fixtures") / "orders.json"
        self.app = LabApplication(json.loads(fixtures.read_text(encoding="utf-8")), active_order_id="order-a")

    def request(self, flow: http.HTTPFlow):
        url = flow.request.pretty_url
        parsed = urlsplit(url)
        if parsed.netloc not in {*FORMATS, PREVIEW_HOST}:
            return
        if flow.request.method != "GET":
            flow.response = http.Response.make(405, b"POLAR lab: unavailable", {"Cache-Control": "no-store"})
            return
        outcome = self.app.handle(url, datetime.now(timezone.utc))
        if outcome is not None:
            status, headers, body = outcome
            flow.response = http.Response.make(status, body, headers)


addons = [LabAddon()]
