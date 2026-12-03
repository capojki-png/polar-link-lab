import importlib.util
import sys
import types
import unittest
from pathlib import Path

PROXY = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(PROXY))


class FakeResponse:
    @staticmethod
    def make(status, body, headers):
        return status, body, headers


class BankHandoffTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        fake = types.ModuleType("mitmproxy")
        fake.http = types.SimpleNamespace(Response=FakeResponse, HTTPFlow=object)
        sys.modules["mitmproxy"] = fake
        spec = importlib.util.spec_from_file_location("bank_handoff", PROXY / "bank_handoff.py")
        mod = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(mod)
        cls.addon = mod.BankHandoff()

    def flow(self, host, path, method="GET", scheme="https", port=443,
             pretty_host=None, sni=None, headers=None):
        if sni is None and host == "www.bystrobank.ru":
            sni = host
        if headers is None:
            headers = {"Sec-Fetch-Mode": "navigate", "Sec-Fetch-Dest": "document"}
        request = types.SimpleNamespace(host=host, pretty_host=pretty_host or host,
                                        path=path, method=method,
                                        scheme=scheme, port=port, headers=headers)
        return types.SimpleNamespace(request=request,
                                     client_conn=types.SimpleNamespace(sni=sni),
                                     response=None)

    def test_exact_link_redirects_to_polar_review(self):
        ident = "BD20100006729KI68FRAG0TSNJUBPB3S"
        flow = self.flow("www.bystrobank.ru", "/sbp/c2b//" + ident)
        self.addon.request(flow)
        status, body, headers = flow.response
        self.assertEqual(status, 302)
        self.assertEqual(headers["Location"],
                         "https://t.me/PolarWallet_bot?startapp=bankqr_" + ident)
        self.assertEqual(headers["Cache-Control"], "no-store")
        self.assertEqual(body, b"")

    def test_wireguard_ip_destination_uses_authority_and_sni(self):
        ident = "BD20100006729KI68FRAG0TSNJUBPB3S"
        flow = self.flow("92.61.19.254", "/sbp/c2b//" + ident,
                         pretty_host="www.bystrobank.ru",
                         sni="www.bystrobank.ru")
        self.addon.request(flow)
        self.assertEqual(flow.response[0], 302)

    def test_wireguard_sni_mismatch_does_not_redirect(self):
        ident = "BD20100006729KI68FRAG0TSNJUBPB3S"
        flow = self.flow("92.61.19.254", "/sbp/c2b//" + ident,
                         pretty_host="www.bystrobank.ru",
                         sni="other.example")
        self.addon.request(flow)
        self.assertIsNone(flow.response)

    def test_subresource_and_iframe_do_not_redirect(self):
        ident = "BD20100006729KI68FRAG0TSNJUBPB3S"
        for headers in (
            {"Sec-Fetch-Mode": "no-cors", "Sec-Fetch-Dest": "image"},
            {"Sec-Fetch-Mode": "navigate", "Sec-Fetch-Dest": "iframe"},
            {},
        ):
            with self.subTest(headers=headers):
                flow = self.flow("www.bystrobank.ru", "/sbp/c2b//" + ident,
                                 headers=headers)
                self.addon.request(flow)
                self.assertIsNone(flow.response)

    def test_missing_sni_does_not_redirect(self):
        ident = "BD20100006729KI68FRAG0TSNJUBPB3S"
        flow = self.flow("92.61.19.254", "/sbp/c2b//" + ident,
                         pretty_host="www.bystrobank.ru")
        self.addon.request(flow)
        self.assertIsNone(flow.response)

    def test_other_requests_pass_through_unmodified(self):
        ident = "BD" + "A1" * 15
        exact = "/sbp/c2b//" + ident
        samples = [
            self.flow("bystrobank.ru", exact),
            self.flow("www.bystrobank.ru.evil.example", exact),
            self.flow("www.bystrobank.ru", exact, "POST"),
            self.flow("www.bystrobank.ru", exact, scheme="http", port=80),
            self.flow("www.bystrobank.ru", exact, port=8443),
            self.flow("www.bystrobank.ru", exact + "?sum=100"),
            self.flow("www.bystrobank.ru", exact + "/"),
            self.flow("www.bystrobank.ru", "/sbp/c2b/" + ident),
            self.flow("www.bystrobank.ru", exact[:-1]),
            self.flow("www.bystrobank.ru", exact.lower()),
            self.flow("www.bystrobank.ru", "/login"),
        ]
        for flow in samples:
            with self.subTest(path=flow.request.path, host=flow.request.host):
                self.addon.request(flow)
                self.assertIsNone(flow.response)


if __name__ == "__main__":
    unittest.main()
