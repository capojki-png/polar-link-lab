#!/bin/bash
set -euo pipefail
STATE_DIR=${POLAR_LAB_STATE_DIR:-"$HOME/Library/Application Support/POLAR Link Lab"}
LABEL=${POLAR_LAB_LABEL:-local.polar-link-lab}
if [[ ! "$LABEL" =~ ^local\.polar-link-lab(-[A-Za-z0-9-]+)?$ ]]; then
  echo "Invalid launch service label" >&2; exit 2
fi
DOMAIN="gui/$(id -u)"
if ! launchctl print "$DOMAIN/$LABEL" >/dev/null 2>&1; then
  echo "POLAR lab proxy is stopped"
  exit 0
fi
launchctl bootout "$DOMAIN/$LABEL"
for _ in {1..50}; do
  if ! launchctl print "$DOMAIN/$LABEL" >/dev/null 2>&1; then
    echo "POLAR lab proxy stopped"
    exit 0
  fi
  sleep 0.1
done
echo "Proxy did not stop cleanly" >&2
exit 1
