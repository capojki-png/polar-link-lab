#!/bin/bash
# Short, explicit iPhone test on a trusted LAN. Uses the user's existing lab CA.
set -euo pipefail
umask 077

if [[ $# != 3 || $1 != --local-bank-test ]]; then
  echo "Usage: $0 --local-bank-test <Mac private IPv4> <port>" >&2
  exit 2
fi
HOST=$2
PORT=$3
python3 - "$HOST" "$PORT" <<'PY'
import ipaddress, sys
try:
    ip = ipaddress.IPv4Address(sys.argv[1])
    port = int(sys.argv[2])
except ValueError:
    sys.exit(1)
if not ip.is_private or ip.is_loopback or not 1024 <= port <= 65535:
    sys.exit(1)
PY

STATE_DIR="$HOME/Library/Application Support/POLAR Link Lab"
if [[ ! -s "$STATE_DIR/proxy.htpasswd" || ! -s "$STATE_DIR/mitm/mitmproxy-ca-cert.pem" ]]; then
  echo "Existing lab proxy credentials and CA are required for this local test" >&2
  exit 2
fi
if lsof -nP -iTCP:"$PORT" -sTCP:LISTEN >/dev/null; then
  echo "Port is already in use" >&2
  exit 2
fi

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
exec mitmdump --mode regular --listen-host "$HOST" --listen-port "$PORT" \
  --proxyauth "@$STATE_DIR/proxy.htpasswd" \
  --allow-hosts '^www\.bystrobank\.ru:443$' \
  --set "confdir=$STATE_DIR/mitm" \
  --set "ssl_verify_upstream_trusted_ca=$SCRIPT_DIR/trust/russian_trusted_root_ca_pem.crt" \
  --set block_global=true --set block_private=false \
  --set upstream_cert=false --set connection_strategy=lazy \
  --flow-detail 0 --quiet -s "$SCRIPT_DIR/bank_handoff.py"
