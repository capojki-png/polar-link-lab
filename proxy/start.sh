#!/bin/bash
# Start a private, test-only mitmproxy for synthetic POLAR lab hosts.
set -euo pipefail
umask 077

usage() { echo "Usage: $0 [--validate] [--public-aliases] <Mac LAN IPv4 or 127.0.0.1> [port]" >&2; exit 2; }
VALIDATE=0
PUBLIC_ALIASES=0
while [[ "${1:-}" == --* ]]; do
  case "$1" in
    --validate) VALIDATE=1 ;;
    --public-aliases) PUBLIC_ALIASES=1 ;;
    *) usage ;;
  esac
  shift
done
[[ $# -ge 1 && $# -le 2 ]] || usage
LAB_HOST=$1
LAB_PORT=${2:-8899}
python3 - "$LAB_HOST" "$LAB_PORT" <<'PY' || exit 2
import ipaddress, sys
try:
    ip = ipaddress.IPv4Address(sys.argv[1])
    port = int(sys.argv[2])
except ValueError:
    sys.exit(1)
allowed = [ipaddress.IPv4Network(cidr) for cidr in
           ("127.0.0.0/8", "10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16")]
if not any(ip in network for network in allowed) or not 1024 <= port <= 65535:
    sys.exit(1)
PY
if [[ "$VALIDATE" == 1 ]]; then exit 0; fi

for tool in mitmdump htpasswd openssl ifconfig awk launchctl lsof; do
  command -v "$tool" >/dev/null || { echo "Missing dependency: $tool" >&2; exit 2; }
done
if [[ "$LAB_HOST" != "127.0.0.1" ]] && ! ifconfig | awk -v host="$LAB_HOST" '$1 == "inet" && $2 == host { found=1 } END { exit !found }'; then
  echo "Bind address is not assigned to this Mac" >&2; exit 2
fi

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
STATE_DIR=${POLAR_LAB_STATE_DIR:-"$HOME/Library/Application Support/POLAR Link Lab"}
SOURCE_ROOT=$(git -C "$SCRIPT_DIR" rev-parse --show-toplevel 2>/dev/null || true)
if [[ -z "$SOURCE_ROOT" ]]; then SOURCE_ROOT=$(cd "$SCRIPT_DIR/.." && pwd); fi
if ! python3 - "$STATE_DIR" "$SOURCE_ROOT" <<'PY'
from pathlib import Path
import sys
state, repo = (Path(s).expanduser().resolve() for s in sys.argv[1:])
sys.exit(1 if state == repo or repo in state.parents else 0)
PY
then
  echo "Runtime state cannot be placed inside the source repository" >&2
  exit 2
fi
mkdir -p "$STATE_DIR/mitm"
chmod 700 "$STATE_DIR" "$STATE_DIR/mitm"
LABEL=${POLAR_LAB_LABEL:-local.polar-link-lab}
if [[ ! "$LABEL" =~ ^local\.polar-link-lab(-[A-Za-z0-9-]+)?$ ]]; then
  echo "Invalid launch service label" >&2; exit 2
fi
DOMAIN="gui/$(id -u)"
if launchctl print "$DOMAIN/$LABEL" >/dev/null 2>&1; then
  echo "POLAR lab proxy is already running" >&2; exit 2
fi

AUTH_FILE="$STATE_DIR/proxy.htpasswd"
CREDS_FILE="$STATE_DIR/credentials.txt"
if [[ ! -s "$AUTH_FILE" || ! -s "$CREDS_FILE" ]]; then
  PASSWORD=$(openssl rand -base64 24)
  printf '%s\n' "$PASSWORD" | htpasswd -ciB "$AUTH_FILE" polar-lab >/dev/null 2>&1
  printf 'username=polar-lab\npassword=%s\n' "$PASSWORD" > "$CREDS_FILE"
  chmod 600 "$AUTH_FILE" "$CREDS_FILE"
fi

PLIST_FILE="$STATE_DIR/proxy.plist"
ERROR_LOG="$STATE_DIR/proxy-errors.log"
touch "$ERROR_LOG"
chmod 600 "$ERROR_LOG"
python3 - "$PLIST_FILE" "$LABEL" "$(command -v mitmdump)" "$LAB_HOST" "$LAB_PORT" "$AUTH_FILE" "$STATE_DIR/mitm" "$SCRIPT_DIR" "$ERROR_LOG" "$PUBLIC_ALIASES" <<'PY'
import plistlib, sys
plist, label, mitmdump, host, port, auth, confdir, scriptdir, error_log, public_aliases = sys.argv[1:]
args = [mitmdump, "--mode", "regular", "--listen-host", host, "--listen-port", port,
        "--proxyauth", "@" + auth,
        "--allow-hosts", r"^bank\.lab\.polar\.test:443$",
        "--allow-hosts", r"^gateway\.lab\.polar\.test:443$",
        "--allow-hosts", r"^preview\.lab\.polar\.test:443$",
        ]
if public_aliases == "1":
    args += ["--allow-hosts", r"^bank\.lab\.polarw\.app:443$",
             "--allow-hosts", r"^gateway\.lab\.polarw\.app:443$",
             "--allow-hosts", r"^preview\.lab\.polarw\.app:443$"]
args += ["--set", "confdir=" + confdir, "--set", "block_global=true",
        "--set", "block_private=false", "--set", "upstream_cert=false",
        "--set", "connection_strategy=lazy", "--flow-detail", "0", "--quiet",
        "-s", scriptdir + "/addon.py"]
with open(plist, "wb") as out:
    plistlib.dump({"Label": label, "ProgramArguments": args, "WorkingDirectory": scriptdir,
                   "RunAtLoad": True, "KeepAlive": True,
                   "EnvironmentVariables": {"POLAR_LAB_PUBLIC_ALIASES": public_aliases},
                   "StandardOutPath": "/dev/null", "StandardErrorPath": error_log}, out)
PY
chmod 600 "$PLIST_FILE"
STARTED=1
trap 'if [[ "$STARTED" == 1 ]]; then launchctl bootout "$DOMAIN/$LABEL" >/dev/null 2>&1 || true; fi' EXIT
launchctl bootstrap "$DOMAIN" "$PLIST_FILE"
READY=0
for _ in {1..50}; do
  JOB_INFO=$(launchctl print "$DOMAIN/$LABEL" 2>/dev/null || true)
  if [[ "$JOB_INFO" == *"state = running"* ]]; then
    JOB_PID=$(printf '%s\n' "$JOB_INFO" | awk '$1 == "pid" && $2 == "=" { print $3; exit }')
    if [[ "$JOB_PID" =~ ^[0-9]+$ ]] && \
       lsof -nP -a -p "$JOB_PID" -iTCP:"$LAB_PORT" -sTCP:LISTEN -F n 2>/dev/null | \
       awk -v target="n$LAB_HOST:$LAB_PORT" '$0 == target { found=1 } END { exit !found }'; then
      READY=1
      break
    fi
  fi
  sleep 0.1
done
if [[ "$READY" != 1 ]]; then
  echo "Proxy failed to start (port may be busy)" >&2
  exit 1
fi

CA_FILE="$STATE_DIR/mitm/mitmproxy-ca-cert.pem"
if [[ ! -s "$CA_FILE" ]]; then
  echo "Proxy started, but CA is not ready" >&2
  exit 1
fi
PROFILE_FILE="$STATE_DIR/polar-link-lab.mobileconfig"
python3 "$SCRIPT_DIR/ios_profile.py" "$CA_FILE" "$PROFILE_FILE"
CA_FINGERPRINT=$(openssl x509 -in "$CA_FILE" -noout -fingerprint -sha256 | awk -F= '{ print $2 }')
echo "POLAR lab proxy: $LAB_HOST:$LAB_PORT"
echo "CA public certificate: $CA_FILE"
echo "CA SHA-256 fingerprint: $CA_FINGERPRINT"
echo "iPhone certificate profile: $PROFILE_FILE"
echo "Private credentials file: $CREDS_FILE"
echo "Use only on a trusted local Wi-Fi network; stop with ./stop.sh."
STARTED=0
