"""Synthetic checkout responses. No real payment endpoint is contacted."""

import html
import secrets
from datetime import timedelta
from urllib.parse import urlsplit

from lab_match import FORMATS, PUBLIC_FORMATS, match_order


PREVIEW_HOST = "preview.lab.polar.test"
PUBLIC_PREVIEW_HOST = "preview.lab.polarw.app"
TOKEN_LIFETIME = timedelta(seconds=60)


class LabApplication:
    def __init__(self, orders: list[dict], active_order_id: str, *, allow_public_aliases: bool = False):
        self.orders = orders
        active = [order for order in orders if order.get("order_id") == active_order_id]
        if len(active) != 1:
            raise ValueError("lab must have exactly one independently selected active order")
        self.active_order = active[0]
        self.allow_public_aliases = allow_public_aliases
        self.formats = {**FORMATS, **PUBLIC_FORMATS} if allow_public_aliases else FORMATS
        self.preview_hosts = {PREVIEW_HOST, PUBLIC_PREVIEW_HOST} if allow_public_aliases else {PREVIEW_HOST}
        self.pending = {}
        self.matched_count = 0

    def handle(self, url: str, now):
        parsed = urlsplit(url)
        if self.allow_public_aliases and parsed.hostname in {*PUBLIC_FORMATS, PUBLIC_PREVIEW_HOST} \
                and (parsed.scheme != "https" or parsed.netloc not in {*PUBLIC_FORMATS, PUBLIC_PREVIEW_HOST}):
            return self._error(404)
        if parsed.scheme == "https" and parsed.netloc in self.preview_hosts:
            token = parsed.path.removeprefix("/o/") if parsed.path.startswith("/o/") else ""
            item = self.pending.get(token) if token and not parsed.query and not parsed.fragment else None
            if item is None or item[2] != parsed.netloc or now - item[1] > TOKEN_LIFETIME or now < item[1]:
                return self._error(404)
            del self.pending[token]
            order = item[0]
            name = html.escape(order["merchant_name"], quote=True)
            order_id = html.escape(order["order_id"], quote=True)
            amount = order["amount_minor"] / 100
            page = f"""<!doctype html><html lang="ru"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>POLAR · тестовый предпросмотр</title><style>body{{font:18px system-ui;max-width:32rem;margin:2rem auto;padding:1rem;background:#071424;color:#edf6ff}}.box{{padding:1.5rem;border:1px solid #6be4ed;border-radius:20px}}strong{{color:#6be4ed}}small{{color:#b4cad7}}</style>
<div class="box"><strong>ТЕСТ · СПИСАНИЯ НЕТ</strong><h1>POLAR</h1><p>Заказ: {order_id}</p><p>Получатель: {name}</p><p>Сумма: {amount:,.2f} ₽</p><small>Проверка распознавания ссылки. Оплата отключена.</small></div></html>""".replace(f"{amount:,.2f}", f"{amount:,.2f}".replace(",", " ").replace(".", ","))
            return (200, self._headers("text/html; charset=utf-8"), page.encode("utf-8"))
        if parsed.scheme == "https" and parsed.netloc in self.formats:
            order = match_order(url, self.orders, now, allow_public_aliases=self.allow_public_aliases)
            if order is None or any(order[key] != self.active_order[key]
                                    for key in ("order_id", "qr_id", "merchant_id", "amount_minor", "currency")):
                return self._error(400)
            for old_token, (_, created, _) in list(self.pending.items()):
                if now - created > TOKEN_LIFETIME or now < created:
                    del self.pending[old_token]
            if len(self.pending) >= 128:
                self.pending.pop(next(iter(self.pending)))
            token = secrets.token_urlsafe(24)
            preview_host = PUBLIC_PREVIEW_HOST if parsed.netloc in PUBLIC_FORMATS else PREVIEW_HOST
            self.pending[token] = (order, now, preview_host)
            self.matched_count += 1
            return (302, {**self._headers("text/plain; charset=utf-8"),
                          "Location": f"https://{preview_host}/o/{token}"}, b"")
        return None

    @staticmethod
    def _headers(content_type):
        return {"Content-Type": content_type, "Cache-Control": "no-store", "Referrer-Policy": "no-referrer",
                "X-Content-Type-Options": "nosniff"}

    @classmethod
    def _error(cls, status):
        return (status, cls._headers("text/plain; charset=utf-8"), b"POLAR lab: unavailable")
