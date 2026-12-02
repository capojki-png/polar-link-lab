import os
from pathlib import Path
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[1]
PACKAGE = ROOT / "src/ru/polar/linklab"
ANDROID = "{http://schemas.android.com/apk/res/android}"


class AndroidSourceTest(unittest.TestCase):
    def test_application_exposes_only_launcher_and_requests_no_permissions(self):
        manifest = ET.parse(ROOT / "AndroidManifest.xml").getroot()
        self.assertEqual(manifest.attrib["package"], "ru.polar.linklab")
        self.assertFalse(any(node.tag.startswith("uses-permission") for node in manifest))
        app = manifest.find("application")
        self.assertEqual(app.attrib[ANDROID + "allowBackup"], "false")
        self.assertEqual(app.attrib[ANDROID + "usesCleartextTraffic"], "false")
        self.assertEqual([node.tag for node in app], ["activity"])
        activity = app.find("activity")
        self.assertEqual(activity.attrib[ANDROID + "exported"], "true")
        actions = activity.findall("./intent-filter/action")
        self.assertEqual([node.attrib[ANDROID + "name"] for node in actions], ["android.intent.action.MAIN"])

    def test_manual_setup_text_communicates_unknown_ca_and_missing_endpoint(self):
        resources = ET.parse(ROOT / "res/values/strings.xml").getroot()
        strings = {item.attrib["name"]: item.text or "" for item in resources.findall("string")}
        self.assertIn("СПИСАНИЯ НЕТ", strings["lab_status"])
        self.assertIn("вручную", strings["setup_proxy"])
        self.assertIn("вручную", strings["setup_ca"])
        self.assertIn("не проверено", strings["ca_unknown"].lower())
        self.assertIn("адрес и порт", strings["endpoint_required"].lower())
        self.assertIn("удалите", strings["cleanup"].lower())
        self.assertIn("вне приложения", strings["setup_auth"].lower())

    def test_activity_opens_only_fixed_checkout_in_chrome(self):
        source = (PACKAGE / "MainActivity.java").read_text()
        self.assertIn("endpoint.checkoutUrl()", source)
        self.assertIn('launch.setPackage("com.android.chrome")', source)
        self.assertIn("Settings.ACTION_WIFI_SETTINGS", source)
        self.assertIn("Settings.ACTION_SECURITY_SETTINGS", source)
        self.assertNotIn("getIntent()", source)
        self.assertNotIn("WebView", source)

    def test_sources_contain_no_private_keys_passwords_or_payment_api(self):
        sources = list(PACKAGE.rglob("*.java")) + list((ROOT / "res").rglob("*.xml"))
        self.assertGreaterEqual(len(sources), 3)
        for file in sources:
            with self.subTest(file=file.name):
                source = file.read_text()
                self.assertNotRegex(source, r"-----BEGIN [^-\n]*PRIVATE KEY-----")
                self.assertNotRegex(source, r"(?i)(?:password|secret|token)\s*=\s*\"[^\"]+\"")
                self.assertNotIn("/api/qr-payments", source)
                self.assertNotIn("qr.nspk.ru", source)

    def test_endpoint_validation_and_exact_synthetic_url(self):
        java_home = os.environ.get("JAVA_HOME")
        if not java_home:
            candidates = sorted((Path.home() / ".polar-android-build/jdk").glob("*/Contents/Home"))
            java_home = candidates[0] if candidates else None
        java = Path(java_home) / "bin/java" if java_home else "java"
        javac = Path(java_home) / "bin/javac" if java_home else "javac"
        tests = ROOT / "tests/LabCheckoutTest.java"
        with tempfile.TemporaryDirectory() as output:
            subprocess.run([javac, "--release", "8", "-d", output, PACKAGE / "LabCheckout.java", tests], check=True)
            result = subprocess.run([java, "-cp", output, "ru.polar.linklab.LabCheckoutTest"],
                                    capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("Java endpoint cases passed", result.stdout)


if __name__ == "__main__":
    unittest.main()
