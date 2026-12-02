import sys
import unittest
from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import urlsplit

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from lab_app import LabApplication


QR_A = "BD" + "0" * 29 + "1"
QR_B = "BD" + "0" * 29 + "2"
NOW = datetime(2026, 12, 2, 12, 0, tzinfo=timezone.utc)
ORDERS = [
    {"order_id": "order-a", "qr_id": QR_A, "merchant_id": "merchant-a", "merchant_name": "<script>alert(1)</script>",
     "amount_minor": 10000, "currency": "RUB", "expires_at": "2026-12-03T00:00:00+00:00"},
    {"order_id": "order-b", "qr_id": QR_B, "merchant_id": "merchant-b", "merchant_name": "Другой магазин",
     "amount_minor": 10000, "currency": "RUB", "expires_at": "2026-12-03T00:00:00+00:00"},
]
QUERY = "order=order-a&type=02&sum=10000&cur=RUB"


class LabApplicationTests(unittest.TestCase):
    def setUp(self):
        self.app = LabApplication(ORDERS, active_order_id="order-a")

    def test_bank_link_redirects_once_to_preview(self):
        bank = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY}"
        status, headers, body = self.app.handle(bank, NOW)
        self.assertEqual(status, 302)
        self.assertEqual(body, b"")
        self.assertTrue(headers["Location"].startswith("https://preview.lab.polar.test/o/"))
        preview_status, preview_headers, html = self.app.handle(headers["Location"], NOW)
        self.assertEqual(preview_status, 200)
        self.assertIn("ТЕСТ · СПИСАНИЯ НЕТ".encode(), html)
        self.assertIn("order-a".encode(), html)
        self.assertIn("100,00 ₽".encode(), html)
        self.assertEqual(preview_headers["Cache-Control"], "no-store")
        self.assertEqual(self.app.handle(headers["Location"], NOW)[0], 404)

    def test_public_alias_redirects_only_to_public_preview(self):
        app = LabApplication(ORDERS, active_order_id="order-a", allow_public_aliases=True)
        bank = f"https://bank.lab.polarw.app/sbp/c2b//{QR_A}?{QUERY}"
        status, headers, body = app.handle(bank, NOW)
        self.assertEqual((status, body), (302, b""))
        self.assertTrue(headers["Location"].startswith("https://preview.lab.polarw.app/o/"))
        self.assertEqual(app.handle(headers["Location"].replace("polarw.app", "polar.test"), NOW)[0], 404)
        preview_status, _, page = app.handle(headers["Location"], NOW)
        self.assertEqual(preview_status, 200)
        self.assertIn("ТЕСТ · СПИСАНИЯ НЕТ".encode(), page)

    def test_public_alias_bad_requests_are_local_refusals(self):
        app = LabApplication(ORDERS, active_order_id="order-a", allow_public_aliases=True)
        paths = ("/other", f"/sbp/c2b//{QR_B}?{QUERY}",
                 f"/sbp/c2b//{QR_A}?{QUERY}&extra=1")
        for path in paths:
            with self.subTest(path=path):
                status, headers, _ = app.handle("https://bank.lab.polarw.app" + path, NOW)
                self.assertIn(status, (400, 404))
                self.assertNotIn("Location", headers)
        self.assertIsNone(app.handle("https://www.polarw.app/", NOW))

    def test_second_format_works(self):
        bank = f"https://gateway.lab.polar.test/pay/bank/{QR_A}?{QUERY}"
        self.assertEqual(self.app.handle(bank, NOW)[0], 302)

    def test_wrong_recipient_same_amount_never_gets_preview(self):
        bank = f"https://bank.lab.polar.test/sbp/c2b//{QR_B}?{QUERY}"
        status, headers, _ = self.app.handle(bank, NOW)
        self.assertEqual(status, 400)
        self.assertNotIn("Location", headers)

    def test_complete_order_b_link_is_rejected_during_order_a_session(self):
        app = LabApplication(ORDERS, active_order_id="order-a")
        bank = f"https://bank.lab.polar.test/sbp/c2b//{QR_B}?order=order-b&type=02&sum=10000&cur=RUB"
        status, headers, _ = app.handle(bank, NOW)
        self.assertEqual(status, 400)
        self.assertNotIn("Location", headers)

    def test_expired_link_never_gets_preview(self):
        bank = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY}"
        late = datetime(2026, 12, 3, 0, 0, tzinfo=timezone.utc)
        self.assertEqual(self.app.handle(bank, late)[0], 400)

    def test_direct_preview_cannot_bypass_matcher(self):
        self.assertEqual(self.app.handle("https://preview.lab.polar.test/o/order-a", NOW)[0], 404)

    def test_http_downgrade_does_not_consume_preview_token(self):
        bank = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY}"
        _, headers, _ = self.app.handle(bank, NOW)
        insecure = headers["Location"].replace("https://", "http://", 1)
        self.assertIsNone(self.app.handle(insecure, NOW))
        self.assertEqual(self.app.handle(headers["Location"], NOW)[0], 200)

    def test_preview_token_expires(self):
        from datetime import timedelta
        bank = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY}"
        _, headers, _ = self.app.handle(bank, NOW)
        self.assertEqual(self.app.handle(headers["Location"], NOW + timedelta(seconds=61))[0], 404)

    def test_pending_previews_are_bounded(self):
        bank = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY}"
        for _ in range(150):
            self.app.handle(bank, NOW)
        self.assertLessEqual(len(self.app.pending), 128)

    def test_preview_escapes_merchant_and_hides_qr(self):
        bank = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY}"
        _, headers, _ = self.app.handle(bank, NOW)
        _, preview_headers, html = self.app.handle(headers["Location"], NOW)
        self.assertIn(b"&lt;script&gt;", html)
        self.assertNotIn(b"<script>alert(1)</script>", html)
        self.assertNotIn(QR_A.encode(), html)
        self.assertEqual(preview_headers["Referrer-Policy"], "no-referrer")

    def test_other_hosts_are_not_handled(self):
        self.assertIsNone(self.app.handle("https://example.com/", NOW))


if __name__ == "__main__":
    unittest.main()
