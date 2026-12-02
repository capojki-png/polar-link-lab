import plistlib
import ssl
import subprocess
import tempfile
import unittest
from pathlib import Path

PROXY = Path(__file__).resolve().parents[1]
SCRIPT = PROXY / "ios_profile.py"


class IosProfileTests(unittest.TestCase):
    def test_profile_contains_only_public_root_certificate(self):
        with tempfile.TemporaryDirectory(prefix="polar-ios-profile-") as temp:
            key = Path(temp) / "key.pem"
            cert = Path(temp) / "cert.pem"
            profile = Path(temp) / "polar-lab.mobileconfig"
            subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "1",
                            "-subj", "/CN=POLAR Lab Test", "-keyout", str(key), "-out", str(cert)],
                           capture_output=True, check=True)
            created = subprocess.run(["python3", str(SCRIPT), str(cert), str(profile)], capture_output=True)
            self.assertEqual(created.returncode, 0, created.stderr)
            raw = profile.read_bytes()
            data = plistlib.loads(raw)
            self.assertEqual(data["PayloadType"], "Configuration")
            root = data["PayloadContent"][0]
            self.assertEqual(root["PayloadType"], "com.apple.security.root")
            self.assertEqual(root["PayloadContent"], ssl.PEM_cert_to_DER_cert(cert.read_text()))
            self.assertNotIn(b"PRIVATE KEY", raw)
            self.assertNotIn(b"password=", raw)


if __name__ == "__main__":
    unittest.main()
