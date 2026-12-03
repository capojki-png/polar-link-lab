"""Opt-in BystroBank SBP URL handoff. No request bodies or bank data are stored."""

import re

from mitmproxy import http


_PATH = re.compile(r"^/sbp/c2b//(BD[A-Z0-9]{30})$")
_HOST = "www.bystrobank.ru"
_DESTINATION = "https://t.me/PolarWallet_bot?startapp=bankqr_"


class BankHandoff:
    def request(self, flow: http.HTTPFlow) -> None:
        request = flow.request
        if (request.method != "GET" or request.scheme != "https"
                or request.host != _HOST or request.port != 443):
            return
        match = _PATH.fullmatch(request.path)
        if match is None:
            return
        flow.response = http.Response.make(302, b"", {
            "Location": _DESTINATION + match.group(1),
            "Cache-Control": "no-store",
            "Referrer-Policy": "no-referrer",
            "Content-Security-Policy": "default-src 'none'",
        })


addons = [BankHandoff()]
