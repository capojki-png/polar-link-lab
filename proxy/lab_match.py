"""Strict matcher for the synthetic POLAR payment-link lab only."""

import re
from datetime import datetime
from urllib.parse import parse_qsl, urlsplit


QR_ID = re.compile(r"BD[A-Za-z0-9]{30}\Z")
FORMATS = {
    "bank.lab.polar.test": re.compile(r"/sbp/c2b//(BD[A-Za-z0-9]{30})\Z"),
    "gateway.lab.polar.test": re.compile(r"/pay/bank/(BD[A-Za-z0-9]{30})\Z"),
}
PUBLIC_FORMATS = {
    "bank.lab.polarw.app": re.compile(r"/sbp/c2b//(BD[A-Za-z0-9]{30})\Z"),
    "gateway.lab.polarw.app": re.compile(r"/pay/bank/(BD[A-Za-z0-9]{30})\Z"),
}
QUERY_KEYS = {"order", "type", "sum", "cur"}


def qr_url(qr_id: str, amount_minor: int) -> str:
    if not QR_ID.fullmatch(qr_id) or not isinstance(amount_minor, int) or amount_minor <= 0:
        raise ValueError("invalid synthetic QR")
    return f"https://qr.nspk.ru/{qr_id}?type=02&sum={amount_minor}&cur=RUB"


def match_order(url: str, orders: list[dict], now: datetime, *, allow_public_aliases: bool = False) -> dict | None:
    """Return the one matching lab order. Never fetch the URL or trust its amount."""
    try:
        parsed = urlsplit(url)
        formats = {**FORMATS, **PUBLIC_FORMATS} if allow_public_aliases else FORMATS
        if parsed.scheme != "https" or parsed.fragment or parsed.netloc not in formats:
            return None
        path_match = formats[parsed.netloc].fullmatch(parsed.path)
        if not path_match or "%" in parsed.query:
            return None
        pairs = parse_qsl(parsed.query, keep_blank_values=True, strict_parsing=True)
        if len(pairs) != 4 or {key for key, _ in pairs} != QUERY_KEYS:
            return None
        params = dict(pairs)
        if params["type"] != "02" or params["cur"] != "RUB" or not re.fullmatch(r"[1-9][0-9]*", params["sum"]):
            return None
        qr_id = path_match.group(1)
        matching = [o for o in orders if o.get("qr_id") == qr_id and o.get("order_id") == params["order"]
                    and o.get("amount_minor") == int(params["sum"]) and o.get("currency") == "RUB"
                    and datetime.fromisoformat(o["expires_at"]) > now]
        if len(matching) != 1:
            return None
        return {**matching[0], "qr_url": qr_url(qr_id, matching[0]["amount_minor"])}
    except (ValueError, KeyError, TypeError, OverflowError):
        return None
