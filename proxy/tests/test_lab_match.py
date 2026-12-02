import sys
import unittest
from datetime import datetime, timezone
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from lab_match import match_order, qr_url


QR_A = "BD" + "0" * 29 + "1"
QR_B = "BD" + "0" * 29 + "2"
NOW = datetime(2026, 12, 2, 12, 0, tzinfo=timezone.utc)
ORDERS = [
    {"order_id": "order-a", "qr_id": QR_A, "merchant_id": "merchant-a", "amount_minor": 10000,
     "currency": "RUB", "expires_at": "2026-12-03T00:00:00+00:00"},
    {"order_id": "order-b", "qr_id": QR_B, "merchant_id": "merchant-b", "amount_minor": 10000,
     "currency": "RUB", "expires_at": "2026-12-03T00:00:00+00:00"},
]
QUERY_A = "order=order-a&type=02&sum=10000&cur=RUB"


class MatchOrderTests(unittest.TestCase):
    def test_reserved_test_domain_is_accepted_and_invalid_domain_is_rejected(self):
        new = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY_A}"
        old = f"https://bank.lab.polar.invalid/sbp/c2b//{QR_A}?{QUERY_A}"
        self.assertEqual(match_order(new, ORDERS, NOW)["order_id"], "order-a")
        self.assertIsNone(match_order(old, ORDERS, NOW))

    def test_public_lab_alias_is_opt_in_and_exact(self):
        path = f"/sbp/c2b//{QR_A}?{QUERY_A}"
        url = "https://bank.lab.polarw.app" + path
        self.assertIsNone(match_order(url, ORDERS, NOW))
        self.assertEqual(match_order(url, ORDERS, NOW, allow_public_aliases=True)["order_id"], "order-a")
        self.assertEqual(match_order("https://gateway.lab.polarw.app/pay/bank/" + QR_A + "?" + QUERY_A,
                                     ORDERS, NOW, allow_public_aliases=True)["order_id"], "order-a")
        for bad in ("https://bank.lab.polarw.app.evil.example" + path,
                    "https://user@bank.lab.polarw.app" + path,
                    "https://bank.lab.polarw.app:8443" + path,
                    "https://bank.lab.polarw.app" + path + "&extra=1",
                    "https://bank.lab.polarw.app/sbp/c2b//" + QR_B + "?" + QUERY_A,
                    "https://api.polarw.app" + path):
            with self.subTest(url=bad):
                self.assertIsNone(match_order(bad, ORDERS, NOW, allow_public_aliases=True))

    def test_exact_bank_link_reconstructs_qr(self):
        url = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY_A}"
        got = match_order(url, ORDERS, NOW)
        self.assertEqual(got["order_id"], "order-a")
        self.assertEqual(got["qr_url"], f"https://qr.nspk.ru/{QR_A}?type=02&sum=10000&cur=RUB")

    def test_second_format_uses_same_order(self):
        url = f"https://gateway.lab.polar.test/pay/bank/{QR_A}?{QUERY_A}"
        self.assertEqual(match_order(url, ORDERS, NOW)["order_id"], "order-a")

    def test_wrong_order_with_same_amount_is_rejected(self):
        url = f"https://bank.lab.polar.test/sbp/c2b//{QR_B}?{QUERY_A}"
        self.assertIsNone(match_order(url, ORDERS, NOW))

    def test_expired_order_is_rejected(self):
        url = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY_A}"
        late = datetime(2026, 12, 3, 0, 0, tzinfo=timezone.utc)
        self.assertIsNone(match_order(url, ORDERS, late))

    def test_lookalike_host_is_rejected(self):
        url = f"https://bank.lab.polar.test.evil.example/sbp/c2b//{QR_A}?{QUERY_A}"
        self.assertIsNone(match_order(url, ORDERS, NOW))

    def test_encoded_slash_and_extra_path_are_rejected(self):
        for path in (f"/sbp/c2b//{QR_A}%2F", f"/sbp/c2b//{QR_A}/extra", f"/sbp/c2b//{QR_A}%252F"):
            with self.subTest(path=path):
                self.assertIsNone(match_order(f"https://bank.lab.polar.test{path}?{QUERY_A}", ORDERS, NOW))

    def test_duplicate_or_extra_query_is_rejected(self):
        base = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY_A}"
        for suffix in ("&order=order-b", "&token=secret", "&sum=10000"):
            with self.subTest(suffix=suffix):
                self.assertIsNone(match_order(base + suffix, ORDERS, NOW))

    def test_wrong_amount_or_currency_is_rejected(self):
        base = f"https://bank.lab.polar.test/sbp/c2b//{QR_A}?{QUERY_A}"
        self.assertIsNone(match_order(base.replace("sum=10000", "sum=9999"), ORDERS, NOW))
        self.assertIsNone(match_order(base.replace("cur=RUB", "cur=USD"), ORDERS, NOW))

    def test_non_https_and_userinfo_are_rejected(self):
        path = f"/sbp/c2b//{QR_A}?{QUERY_A}"
        self.assertIsNone(match_order("http://bank.lab.polar.test" + path, ORDERS, NOW))
        self.assertIsNone(match_order("https://user@bank.lab.polar.test" + path, ORDERS, NOW))

    def test_qr_id_length_is_exact(self):
        self.assertEqual(len(QR_A), 32)
        self.assertIsNone(match_order(f"https://bank.lab.polar.test/sbp/c2b//{QR_A}9?{QUERY_A}", ORDERS, NOW))

    def test_qr_url_keeps_only_validated_fields(self):
        self.assertEqual(qr_url(QR_A, 10000), f"https://qr.nspk.ru/{QR_A}?type=02&sum=10000&cur=RUB")


if __name__ == "__main__":
    unittest.main()
