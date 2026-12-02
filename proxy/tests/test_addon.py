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


if __name__ == "__main__":
    unittest.main()
