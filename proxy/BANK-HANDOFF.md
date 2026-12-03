# Local BystroBank handoff probe

`bank_handoff.py` replaces one exact `GET https://www.bystrobank.ru/sbp/c2b//<BD32>` with a 302 to POLAR's Telegram Mini App read-only review. It does not submit a payment or read a request body. Other paths on the bank host pass through; other HTTPS hosts stay encrypted because `--allow-hosts` names only `www.bystrobank.ru:443`.

For a **single-device, trusted-Wi-Fi test**, `run_bank_local.sh --local-bank-test <Mac-LAN-IP> 8900` reuses the already installed POLAR Link Lab CA and private proxy credentials. It binds only to a private address. This is not a public server or a customer installer. Stop it with Ctrl-C after the test. Do not send the CA private key or proxy credentials to anyone.

The host filter cannot distinguish a top-level Safari navigation from an iframe or subresource with the exact same URL. It also decrypts other HTTPS requests to the same bank host while running, even though the addon does not inspect or store their bodies. Do not use this with banking logins or accounts. Turn off the iPhone's proxy and remove CA trust after testing.

The wallet's `bankqr_` route must be deployed and its server-side cashier-preview guard accepted before enabling this with a real QR. Never confirm a payment during a synthetic test. A publicly distributed version needs an encrypted client-to-proxy transport, per-user credentials, revocation, capacity limits, an independently reviewed payment flow, and a real iPhone acceptance test.
