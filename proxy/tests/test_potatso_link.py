import os
import stat
import sys
import tempfile
import unittest
from pathlib import Path
from urllib.parse import urlsplit, unquote

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from potatso_link import build_link, make_artifacts


class PotatsoLinkTests(unittest.TestCase):
    def test_share_link_percent_encodes_credentials(self):
        link = build_link("192.168.0.12", 8899, "polar-lab", "p:@# ?/ü")
        parsed = urlsplit(link)
        self.assertEqual(parsed.scheme, "http")
        self.assertEqual(parsed.hostname, "192.168.0.12")
        self.assertEqual(parsed.port, 8899)
        self.assertEqual(unquote(parsed.password), "p:@# ?/ü")
        self.assertNotIn("p:@# ?/ü", link)

    def test_public_host_and_invalid_port_are_rejected(self):
        for host, port in (("8.8.8.8", 8899), ("192.168.0.12", 80), ("example.com", 8899)):
            with self.subTest(host=host, port=port):
                with self.assertRaises(ValueError):
                    build_link(host, port, "polar-lab", "secret")

    def test_private_artifacts_are_generated_without_leaking_password(self):
        with tempfile.TemporaryDirectory(prefix="polar-potatso-") as temp:
            state = Path(temp)
            creds = state / "credentials.txt"
            creds.write_text("username=polar-lab\npassword=test-pass:123\n")
            output = state / "private"
            result = make_artifacts("192.168.0.12", 8899, creds, output)
            link = (output / "potatso-import.txt").read_text().strip()
            self.assertEqual(link, build_link("192.168.0.12", 8899, "polar-lab", "test-pass:123"))
            self.assertNotIn("test-pass", result)
            self.assertTrue((output / "potatso-import.png").read_bytes().startswith(b"\x89PNG\r\n\x1a\n"))
            self.assertEqual(stat.S_IMODE(output.stat().st_mode), 0o700)
            self.assertEqual(stat.S_IMODE((output / "potatso-import.txt").stat().st_mode), 0o600)
            self.assertEqual(stat.S_IMODE((output / "potatso-import.png").stat().st_mode), 0o600)

    def test_artifacts_cannot_be_written_inside_public_repo(self):
        with tempfile.TemporaryDirectory(prefix="polar-potatso-") as temp:
            creds = Path(temp) / "credentials.txt"
            creds.write_text("username=polar-lab\npassword=test-pass\n")
            forbidden = Path(__file__).resolve().parents[1] / "bad-output"
            with self.assertRaises(ValueError):
                make_artifacts("192.168.0.12", 8899, creds, forbidden)
            self.assertFalse(forbidden.exists())


if __name__ == "__main__":
    unittest.main()
