# Local BystroBank handoff probe

`bank_handoff.py` replaces one exact top-level navigation `GET https://www.bystrobank.ru/sbp/c2b//<BD32>` with a 302 to POLAR's Telegram Mini App read-only review. It requires the bank SNI and `Sec-Fetch-Mode: navigate` / `Sec-Fetch-Dest: document`; clients that omit these fields pass through. It does not submit a payment or read a request body. Other paths on the bank host pass through; other HTTPS hosts stay encrypted because `--allow-hosts` names only `www.bystrobank.ru:443`.

For a **single-device, trusted-Wi-Fi test**, `run_bank_local.sh --local-bank-test <Mac-LAN-IP> 8900` reuses the already installed POLAR Link Lab CA and private proxy credentials. It binds only to a private address. This is not a public server or a customer installer. Stop it with Ctrl-C after the test. Do not send the CA private key or proxy credentials to anyone.

The fetch metadata check rejects normal iframe and subresource requests, but a client can forge these headers, so it cannot prove user intent. The proxy also decrypts other HTTPS requests to the same bank host while running, even though the addon does not inspect or store their bodies. Do not use this with banking logins or accounts. Turn off the iPhone's proxy and remove CA trust after testing.

The wallet's `bankqr_` route must be deployed and its server-side cashier-preview guard accepted before enabling this with a real QR. Never confirm a payment during a synthetic test. A publicly distributed version needs an encrypted client-to-proxy transport, per-user credentials, revocation, capacity limits, an independently reviewed payment flow, and a real iPhone acceptance test.

`run_bank_wireguard_local.sh --local-bank-test` is a second local probe using mitmproxy's WireGuard mode. It is intended for a standard WireGuard client on an Android emulator or test phone; the private WireGuard client profile stays outside the repository. WireGuard routes apps that ignore HTTP proxy settings, but it does not make apps trust the test CA. Android 7+ apps commonly reject user-added CAs unless they opted in. Both probes must stay off unless the user is actively testing.

This WireGuard launcher has one private test client key and one local UDP port. It is not a multi-customer VPN service: mitmproxy's WireGuard instructions use a separate mode/port for a second simultaneous client. Do not copy the test profile to customer devices or expose the local listener as a public endpoint.

BystroBank currently presents a certificate chaining to Russian Trusted Root CA. The public root in `trust/russian_trusted_root_ca_pem.crt` comes from `https://gu-st.ru/content/lending/russian_trusted_root_ca_pem.crt` (SHA-256 of the repository's LF-normalized PEM: `0819977502d9aed2234830f6ffb91f82f401d3674c6e51dd19e16d8b3dbf0eb4`). Both launchers use it to verify the bank's upstream TLS certificate. Never replace this check with `ssl_insecure=true`. Revalidate the bank chain and root before each deployment.
