"""mitmproxy adapter for the synthetic POLAR lab. No production hosts."""

import json
import os
from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import urlsplit

from mitmproxy import http

from lab_app import LabApplication, PREVIEW_HOST, PUBLIC_PREVIEW_HOST
from lab_match import FORMATS, PUBLIC_FORMATS


class LabAddon:
    def __init__(self, *, allow_public_aliases: bool = False):
        fixtures = Path(__file__).with_name("fixtures") / "orders.json"
        self.app = LabApplication(json.loads(fixtures.read_text(encoding="utf-8")), active_order_id="order-a",
                                  allow_public_aliases=allow_public_aliases)
        self.hosts = {*FORMATS, PREVIEW_HOST}
        if allow_public_aliases:
            self.hosts.update({*PUBLIC_FORMATS, PUBLIC_PREVIEW_HOST})

    def server_connect(self, data):
        address = data.server.address
        if address and (address[0] in self.hosts or data.server.sni in self.hosts):
            data.server.error = "POLAR lab: origin disabled"

    def request(self, flow: http.HTTPFlow):
        url = flow.request.pretty_url
        parsed = urlsplit(url)
        if parsed.hostname not in self.hosts:
            return
        if flow.request.method != "GET":
            flow.response = http.Response.make(405, b"POLAR lab: unavailable", {"Cache-Control": "no-store"})
            return
        outcome = self.app.handle(url, datetime.now(timezone.utc))
        if outcome is None:
            flow.response = http.Response.make(404, b"POLAR lab: unavailable", {"Cache-Control": "no-store"})
            return
        status, headers, body = outcome
        flow.response = http.Response.make(status, body, headers)


addons = [LabAddon(allow_public_aliases=os.environ.get("POLAR_LAB_PUBLIC_ALIASES") == "1")]
