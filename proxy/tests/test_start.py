import subprocess
import os
import plistlib
import re
import signal
import socket
import shutil
import stat
import tempfile
import time
import unittest
import uuid
from pathlib import Path

START = Path(__file__).resolve().parents[1] / "start.sh"
STOP = Path(__file__).resolve().parents[1] / "stop.sh"
README = Path(__file__).resolve().parents[1] / "README.md"


class StartValidationTests(unittest.TestCase):
    def test_setup_does_not_offer_certificate_over_http(self):
        self.assertNotIn("http://mitm.it", README.read_text())

    def run_validation(self, host, port="8899"):
        return subprocess.run([str(START), "--validate", host, port], capture_output=True, text=True)

    def test_public_bind_is_refused(self):
        self.assertNotEqual(self.run_validation("8.8.8.8").returncode, 0)

    def test_public_bind_is_refused_with_python_optimization(self):
        env = {**os.environ, "PYTHONOPTIMIZE": "1"}
        result = subprocess.run([str(START), "--validate", "8.8.8.8", "8899"], env=env, capture_output=True)
        self.assertNotEqual(result.returncode, 0)

    def test_loopback_and_private_bind_are_accepted(self):
        self.assertEqual(self.run_validation("127.0.0.1").returncode, 0)
        self.assertEqual(self.run_validation("192.168.0.12").returncode, 0)

    def test_invalid_port_is_refused(self):
        self.assertNotEqual(self.run_validation("127.0.0.1", "0").returncode, 0)
        self.assertNotEqual(self.run_validation("127.0.0.1", "65536").returncode, 0)

    def test_runtime_secrets_cannot_be_written_under_repository(self):
        state = START.parent / "bad-runtime"
        env = {**os.environ, "POLAR_LAB_STATE_DIR": str(state)}
        result = subprocess.run([str(START), "127.0.0.1", "8898"], env=env, capture_output=True, timeout=10)
        self.assertNotEqual(result.returncode, 0)
        self.assertFalse(state.exists())

    def test_service_survives_launcher_and_stops_cleanly(self):
        with tempfile.TemporaryDirectory(prefix="polar-link-lab-") as state:
            with socket.socket() as sock:
                sock.bind(("127.0.0.1", 0))
                port = sock.getsockname()[1]
            label = "local.polar-link-lab-test-" + uuid.uuid4().hex
            env = {**os.environ, "POLAR_LAB_STATE_DIR": state, "POLAR_LAB_LABEL": label}
            try:
                started = subprocess.run([str(START), "127.0.0.1", str(port)], env=env, capture_output=True, text=True, timeout=20)
                self.assertEqual(started.returncode, 0, started.stderr)
                self.assertIn("SHA-256", started.stdout)
                service = subprocess.run(["launchctl", "print", f"gui/{os.getuid()}/{label}"], capture_output=True)
                self.assertEqual(service.returncode, 0)
                with socket.create_connection(("127.0.0.1", port), timeout=3):
                    pass
                self.assertTrue((Path(state) / "mitm" / "mitmproxy-ca-cert.pem").exists())
                with (Path(state) / "proxy.plist").open("rb") as config:
                    args = plistlib.load(config)["ProgramArguments"]
                self.assertIn(r"^preview\.lab\.polar\.test:443$", args)
            finally:
                subprocess.run([str(STOP)], env=env, capture_output=True, timeout=10)

    def test_public_aliases_are_only_enabled_by_explicit_start_flag(self):
        with tempfile.TemporaryDirectory(prefix="polar-link-public-alias-") as state:
            with socket.socket() as sock:
                sock.bind(("127.0.0.1", 0))
                port = sock.getsockname()[1]
            label = "local.polar-link-lab-test-" + uuid.uuid4().hex
            env = {**os.environ, "POLAR_LAB_STATE_DIR": state, "POLAR_LAB_LABEL": label}
            try:
                started = subprocess.run([str(START), "--public-aliases", "127.0.0.1", str(port)],
                                         env=env, capture_output=True, text=True, timeout=20)
                self.assertEqual(started.returncode, 0, started.stderr)
                with (Path(state) / "proxy.plist").open("rb") as config:
                    plist = plistlib.load(config)
                args = plist["ProgramArguments"]
                hosts = [args[i + 1] for i, value in enumerate(args[:-1]) if value == "--allow-hosts"]
                self.assertEqual(set(hosts), {
                    r"^bank\.lab\.polar\.test:443$", r"^gateway\.lab\.polar\.test:443$",
                    r"^preview\.lab\.polar\.test:443$", r"^bank\.lab\.polarw\.app:443$",
                    r"^gateway\.lab\.polarw\.app:443$", r"^preview\.lab\.polarw\.app:443$",
                })
                self.assertEqual(plist["EnvironmentVariables"]["POLAR_LAB_PUBLIC_ALIASES"], "1")
            finally:
                subprocess.run([str(STOP)], env=env, capture_output=True, timeout=10)

    def test_service_recovers_after_process_crash_and_keeps_private_error_log(self):
        with tempfile.TemporaryDirectory(prefix="polar-link-recovery-") as state:
            with socket.socket() as sock:
                sock.bind(("127.0.0.1", 0))
                port = sock.getsockname()[1]
            label = "local.polar-link-lab-test-" + uuid.uuid4().hex
            env = {**os.environ, "POLAR_LAB_STATE_DIR": state, "POLAR_LAB_LABEL": label}
            domain = f"gui/{os.getuid()}/{label}"

            def running_pid():
                result = subprocess.run(["launchctl", "print", domain], capture_output=True, text=True)
                match = re.search(r"^\s*pid = (\d+)\s*$", result.stdout, re.MULTILINE)
                return int(match.group(1)) if match else None

            try:
                started = subprocess.run([str(START), "127.0.0.1", str(port)], env=env,
                                         capture_output=True, text=True, timeout=20)
                self.assertEqual(started.returncode, 0, started.stderr)
                first_pid = running_pid()
                self.assertIsNotNone(first_pid)
                os.kill(first_pid, signal.SIGKILL)
                deadline = time.monotonic() + 20
                while time.monotonic() < deadline:
                    replacement = running_pid()
                    if replacement and replacement != first_pid:
                        try:
                            with socket.create_connection(("127.0.0.1", port), timeout=1):
                                break
                        except OSError:
                            pass
                    time.sleep(0.25)
                else:
                    self.fail("launchd did not restore the proxy listener after mitmdump crashed")
                log = Path(state) / "proxy-errors.log"
                self.assertTrue(log.is_file())
                self.assertEqual(stat.S_IMODE(log.stat().st_mode), 0o600)
                with (Path(state) / "proxy.plist").open("rb") as config:
                    self.assertEqual(plistlib.load(config)["StandardErrorPath"], str(log))
            finally:
                subprocess.run([str(STOP)], env=env, capture_output=True, timeout=10)

    def test_exported_repo_can_keep_state_beside_checkout(self):
        with tempfile.TemporaryDirectory(prefix="polar-export-") as temp:
            checkout = Path(temp) / "checkout"
            shutil.copytree(START.parent, checkout / "proxy", ignore=shutil.ignore_patterns("__pycache__"))
            state = Path(temp) / "state"
            with socket.socket() as sock:
                sock.bind(("127.0.0.1", 0))
                port = sock.getsockname()[1]
            label = "local.polar-link-lab-test-" + uuid.uuid4().hex
            env = {**os.environ, "POLAR_LAB_STATE_DIR": str(state), "POLAR_LAB_LABEL": label}
            try:
                started = subprocess.run([str(checkout / "proxy/start.sh"), "127.0.0.1", str(port)],
                                         env=env, capture_output=True, text=True, timeout=20)
                self.assertEqual(started.returncode, 0, started.stderr)
            finally:
                subprocess.run([str(checkout / "proxy/stop.sh")], env=env, capture_output=True, timeout=10)

    def test_existing_listener_cannot_be_mistaken_for_lab_proxy(self):
        with tempfile.TemporaryDirectory(prefix="polar-occupied-") as state:
            label = "local.polar-link-lab-test-" + uuid.uuid4().hex
            env = {**os.environ, "POLAR_LAB_STATE_DIR": state, "POLAR_LAB_LABEL": label}
            with socket.socket() as free:
                free.bind(("127.0.0.1", 0))
                first_port = free.getsockname()[1]
            first = subprocess.run([str(START), "127.0.0.1", str(first_port)], env=env, capture_output=True, timeout=20)
            self.assertEqual(first.returncode, 0, first.stderr)
            subprocess.run([str(STOP)], env=env, capture_output=True, timeout=10)
            with socket.socket() as occupied:
                occupied.bind(("127.0.0.1", 0))
                occupied.listen()
                port = occupied.getsockname()[1]
                try:
                    result = subprocess.run([str(START), "127.0.0.1", str(port)], env=env,
                                            capture_output=True, timeout=20)
                    self.assertNotEqual(result.returncode, 0)
                    service = subprocess.run(["launchctl", "print", f"gui/{os.getuid()}/{label}"], capture_output=True)
                    self.assertNotEqual(service.returncode, 0,
                                        f"startup={result.stderr.decode(errors='replace')}; service={service.stdout[:600]!r}")
                finally:
                    subprocess.run([str(STOP)], env=env, capture_output=True, timeout=10)


if __name__ == "__main__":
    unittest.main()
