#!/usr/bin/env python3
"""Create private Potatso import files for the local POLAR lab proxy."""

import argparse
import ipaddress
import os
import subprocess
from pathlib import Path
from urllib.parse import quote


PRIVATE_NETS = tuple(ipaddress.IPv4Network(cidr) for cidr in
                     ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16"))


def build_link(host: str, port: int, username: str, password: str) -> str:
    try:
        ip = ipaddress.IPv4Address(host)
    except ipaddress.AddressValueError as exc:
        raise ValueError("Potatso lab proxy requires a private IPv4 address") from exc
    if not any(ip in network for network in PRIVATE_NETS) or not 1024 <= port <= 65535:
        raise ValueError("Potatso lab proxy requires a private IPv4 address and high port")
    if not username or ":" in username or not password or any(ch in username + password for ch in "\r\n"):
        raise ValueError("invalid proxy credentials")
    user = quote(username, safe="")
    secret = quote(password, safe="")
    return f"http://{user}:{secret}@{host}:{port}#POLAR%20Link%20Lab"


def make_artifacts(host: str, port: int, credentials_file: Path, output_dir: Path) -> str:
    repo = Path(__file__).resolve().parents[1]
    output = Path(output_dir).expanduser().resolve()
    if output == repo or repo in output.parents:
        raise ValueError("private import files cannot be written inside the source repository")
    lines = Path(credentials_file).read_text(encoding="utf-8").splitlines()
    if len(lines) != 2 or not lines[0].startswith("username=") or not lines[1].startswith("password="):
        raise ValueError("invalid credentials file")
    link = build_link(host, port, lines[0][len("username="):], lines[1][len("password="):])
    output.mkdir(mode=0o700, parents=True, exist_ok=True)
    output.chmod(0o700)
    link_file = output / "potatso-import.txt"
    qr_file = output / "potatso-import.png"
    previous_umask = os.umask(0o077)
    try:
        link_file.write_text(link + "\n", encoding="utf-8")
        link_file.chmod(0o600)
        subprocess.run(["qrencode", "-l", "H", "-s", "8", "-m", "4", "-o", str(qr_file)],
                       input=link, text=True, capture_output=True, check=True)
        qr_file.chmod(0o600)
    finally:
        os.umask(previous_umask)
    return f"Potatso import link: {link_file}\nPotatso QR: {qr_file}"


def main() -> int:
    parser = argparse.ArgumentParser(description="Create a private Potatso import QR for POLAR Link Lab")
    parser.add_argument("host", help="Mac LAN IPv4 address")
    parser.add_argument("port", type=int, nargs="?", default=8899)
    args = parser.parse_args()
    state = Path.home() / "Library/Application Support/POLAR Link Lab"
    print(make_artifacts(args.host, args.port, state / "credentials.txt", state))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
