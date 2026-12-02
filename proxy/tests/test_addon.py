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
        return (status, body, headers)


class AddonTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        fake = types.ModuleType("mitmproxy")
        fake.http = types.SimpleNamespace(Response=FakeResponse, HTTPFlow=object)
        sys.modules["mitmproxy"] = fake
        spec = importlib.util.spec_from_file_location("lab_addon", PROXY / "addon.py")
        mod = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(mod)
        cls.module = mod
        cls.addon = mod.LabAddon()

    def test_exact_get_receives_synthetic_redirect(self):
        url = "https://bank.lab.polar.test/sbp/c2b//BD000000000000000000000000000001?order=order-a&type=02&sum=10000&cur=RUB"
        flow = types.SimpleNamespace(request=types.SimpleNamespace(pretty_url=url, method="GET"), response=None)
        self.addon.request(flow)
        self.assertEqual(flow.response[0], 302)
        self.assertTrue(flow.response[2]["Location"].startswith("https://preview.lab.polar.test/o/"))

    def test_post_to_synthetic_host_is_refused(self):
        flow = types.SimpleNamespace(request=types.SimpleNamespace(pretty_url="https://bank.lab.polar.test/", method="POST"), response=None)
        self.addon.request(flow)
        self.assertEqual(flow.response[0], 405)

    def test_other_host_is_untouched(self):
        flow = types.SimpleNamespace(request=types.SimpleNamespace(pretty_url="https://example.com/", method="GET"), response=None)
        self.addon.request(flow)
        self.assertIsNone(flow.response)

    def test_public_alias_has_no_origin_fallback_for_bad_path_or_method(self):
        addon = self.module.LabAddon(allow_public_aliases=True)
        for method, url, expected in (
            ("GET", "https://bank.lab.polarw.app/unknown", 400),
            ("POST", "https://bank.lab.polarw.app/unknown", 405),
            ("GET", "https://preview.lab.polarw.app/unknown", 404),
            ("GET", "https://user@bank.lab.polarw.app/unknown", 404),
        ):
            with self.subTest(method=method, url=url):
                flow = types.SimpleNamespace(request=types.SimpleNamespace(pretty_url=url, method=method), response=None)
                addon.request(flow)
                self.assertIsNotNone(flow.response)
                self.assertEqual(flow.response[0], expected)
        unrelated = types.SimpleNamespace(request=types.SimpleNamespace(
            pretty_url="https://api.polarw.app/unknown", method="GET"), response=None)
        addon.request(unrelated)
        self.assertIsNone(unrelated.response)

    def test_lab_hosts_are_denied_upstream_connections(self):
        addon = self.module.LabAddon(allow_public_aliases=True)
        for host, port in (("bank.lab.polar.test", 443), ("bank.lab.polarw.app", 443),
                           ("gateway.lab.polarw.app", 8443), ("preview.lab.polarw.app", 443)):
            with self.subTest(host=host, port=port):
                data = types.SimpleNamespace(server=types.SimpleNamespace(address=(host, port), sni=None, error=None))
                addon.server_connect(data)
                self.assertIsNotNone(data.server.error)
        production = types.SimpleNamespace(server=types.SimpleNamespace(
            address=("api.polarw.app", 443), sni=None, error=None))
        addon.server_connect(production)
        self.assertIsNone(production.server.error)


if __name__ == "__main__":
    unittest.main()
