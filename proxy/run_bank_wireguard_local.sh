#!/bin/bash
# Short system-wide routing probe with mitmproxy's WireGuard mode.
set -euo pipefail
umask 077

if [[ $# != 1 || $1 != --local-bank-test ]]; then
  echo "Usage: $0 --local-bank-test" >&2
  exit 2
fi
STATE_DIR="$HOME/Library/Application Support/POLAR Link Lab"
if [[ ! -s "$STATE_DIR/mitm/mitmproxy-ca-cert.pem" ]]; then
  echo "Existing lab CA is required for this local test" >&2
  exit 2
fi
mkdir -p "$STATE_DIR/wireguard"
chmod 700 "$STATE_DIR/wireguard"
SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
exec mitmdump \
  --mode "wireguard:$STATE_DIR/wireguard/bank-test.conf@51820" \
  --allow-hosts '^www\.bystrobank\.ru:443$' \
  --set "confdir=$STATE_DIR/mitm" \
  --set "ssl_verify_upstream_trusted_ca=$SCRIPT_DIR/trust/russian_trusted_root_ca_pem.crt" \
  --set upstream_cert=false --set connection_strategy=lazy \
  --flow-detail 0 --quiet -s "$SCRIPT_DIR/bank_handoff.py"
