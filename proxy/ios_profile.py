#!/usr/bin/env python3
"""Package a public lab CA certificate for manual iPhone installation."""

import hashlib
import plistlib
import ssl
import sys
import uuid
from pathlib import Path


def make_profile(cert_pem: str) -> bytes:
    der = ssl.PEM_cert_to_DER_cert(cert_pem)
    digest = hashlib.sha256(der).hexdigest()
    root_id = str(uuid.uuid5(uuid.NAMESPACE_URL, "polar-link-lab-root:" + digest)).upper()
    profile_id = str(uuid.uuid5(uuid.NAMESPACE_URL, "polar-link-lab-profile:" + digest)).upper()
    root = {
        "PayloadType": "com.apple.security.root",
        "PayloadVersion": 1,
        "PayloadIdentifier": "ru.polar.linklab.root." + digest[:16],
        "PayloadUUID": root_id,
        "PayloadDisplayName": "POLAR Lab CA (только тест)",
        "PayloadCertificateFileName": "polar-lab-ca.cer",
        "PayloadContent": der,
    }
    profile = {
        "PayloadType": "Configuration",
        "PayloadVersion": 1,
        "PayloadIdentifier": "ru.polar.linklab.profile." + digest[:16],
        "PayloadUUID": profile_id,
        "PayloadDisplayName": "POLAR Link Lab — тестовый сертификат",
        "PayloadDescription": "Только для синтетического теста. После проверки удалите профиль и отключите прокси Wi-Fi.",
        "PayloadOrganization": "POLAR Link Lab",
        "PayloadRemovalDisallowed": False,
        "PayloadContent": [root],
    }
    return plistlib.dumps(profile, fmt=plistlib.FMT_XML)


def main() -> int:
    if len(sys.argv) != 3:
        print("Usage: ios_profile.py <public-ca.pem> <output.mobileconfig>", file=sys.stderr)
        return 2
    source, target = map(Path, sys.argv[1:])
    target.write_bytes(make_profile(source.read_text(encoding="ascii")))
    target.chmod(0o600)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
