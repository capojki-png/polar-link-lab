# POLAR Link Lab proxy

This is a **synthetic test only**. It does not pay, call the POLAR payment API, or intercept real banks. The source is not an internet proxy deployment recipe.

## Start on the Mac

Install mitmproxy 12.3.1, Python 3, OpenSSL and `htpasswd`. Connect Mac and test phone to the same trusted Wi-Fi. Find the Mac's local IPv4 address (`ipconfig getifaddr en0`) and run:

```sh
./start.sh 192.168.0.12 8899
```

Replace the example address with the actual address. The script binds only to that private address, creates a unique CA and a proxy password in `~/Library/Application Support/POLAR Link Lab/`, and refuses a public bind. Read the credentials locally:

```sh
cat "$HOME/Library/Application Support/POLAR Link Lab/credentials.txt"
```

Never commit the CA private key or credentials. The public certificate is `~/Library/Application Support/POLAR Link Lab/mitm/mitmproxy-ca-cert.pem`. Back up neither file for this disposable lab. Use `./stop.sh` to stop the service.

The LaunchAgent restarts mitmdump if it exits unexpectedly. Check it with `launchctl list local.polar-link-lab`; the first column must be a process ID. Startup errors go to the private `~/Library/Application Support/POLAR Link Lab/proxy-errors.log` (mode `0600`). Do not share that log without reviewing it for private information. If the Mac's Wi-Fi IP changes, stop the old service and start it again with the new private IP, then regenerate the Potatso QR.

## iPhone Safari

1. In **Settings → Wi-Fi → ⓘ → Configure Proxy**, select Manual. Enter the Mac's local IP, port `8899`, and the username/password above.
2. Transfer the locally generated `~/Library/Application Support/POLAR Link Lab/polar-link-lab.mobileconfig` directly from your own Mac to the iPhone using AirDrop and open it. This profile contains only the public CA certificate. Check the `CA SHA-256 fingerprint` printed by `start.sh` against the certificate details on the phone before enabling trust. If the phone does not display the fingerprint, verify the transferred certificate on another trusted device or do not enable full trust.
3. In **Settings → General → VPN & Device Management**, install the transferred profile; then **Settings → General → About → Certificate Trust Settings** and enable full trust for this lab CA.
4. Open the test URL below. It should show a POLAR page marked **ТЕСТ · СПИСАНИЯ НЕТ**. The second test host works in the same way.
5. After testing, disable the Wi-Fi proxy, remove the profile and disable/delete trust. `stop.sh` cannot change iPhone settings.

Test link:

```text
https://bank.lab.polar.test/sbp/c2b//BD000000000000000000000000000001?order=order-a&type=02&sum=10000&cur=RUB
```

The domains end in `.test` and resolve only through the lab proxy. The active synthetic order A is selected in `addon.py` independently of the link; order B is a rejection fixture, including when its complete valid link is substituted. This does not establish a trusted relationship to a real merchant order. No production bank or payment network is contacted. Other HTTPS hosts are passed through as encrypted tunnels. Proxy Basic credentials travel over the local HTTP proxy connection, so use only a trusted, isolated Wi-Fi and remove proxy/CA trust promptly after the short test. Apps can ignore Wi-Fi proxy or reject user CA, so this is not device-wide coverage. On iPhone the Wi-Fi proxy does not apply to mobile data. Android setup is documented in `../android/README.md`.

## Optional DNS-resolvable lab aliases

For a short Potatso DNS control, the same synthetic fixtures can use three exact names under a publicly resolvable parent domain. Enable them only if you control the DNS zone and have confirmed that none of these **exact** names is used or scheduled for a production service:

```sh
./start.sh --public-aliases 192.168.0.12 8899
```

Replace the IP with this Mac's current private address. This opt-in adds only `bank.lab.polarw.app`, `gateway.lab.polarw.app` and `preview.lab.polarw.app` on HTTPS port 443 to the interception list. The original `.test` names stay available. Unknown paths and methods on an enabled lab host get a local 4xx response; the lab addon refuses upstream connections to these hosts. The root domain, API, `www`, real banks and payment networks are never added to the interception list. The `.app` test link is:

```text
https://bank.lab.polarw.app/sbp/c2b//BD000000000000000000000000000001?order=order-a&type=02&sum=10000&cur=RUB
```

Its redirect remains on `preview.lab.polarw.app`; it never becomes a real payment URL. Do not rely on the current behavior of the public Cloudflare origin as a safety control: DNS, routes and certificates can change. If any exact alias becomes a real service, stop the lab proxy and remove `--public-aliases` before using that service. Do not publish the private QR or credentials. With Potatso off, the direct `.app` URL is **not** a substitute for the local lab preview.

In Potatso use the existing HTTP node with TLS **off**, Global mode and iPhone Wi-Fi proxy **off**. If the node still times out, check iOS **Settings → Privacy & Security → Local Network** for Potatso and run Potatso's connection/DNS diagnostics. Lack of local-network permission is a possible cause, not a confirmed diagnosis. A Mac DNS lookup does not prove that Potatso's VPN resolves or routes the alias correctly.

Apple's manual CA trust steps: https://support.apple.com/en-us/102390. Apple's Wi-Fi proxy settings: https://support.apple.com/guide/iphone/manage-wi-fi-settings-iphw5gjwl8k2/ios.

## iPhone with Potatso

Potatso can import this lab's HTTP proxy from a QR code. Install `qrencode` on the Mac (`brew install qrencode`), start the proxy, then create the **private** import files:

```sh
python3 potatso_link.py 192.168.0.12 8899
```

Replace the example address with the Mac's current local IP. The command writes `potatso-import.png` and `potatso-import.txt` next to the private credentials file, outside this repository. The QR **contains the proxy password**: show it only on your own Mac or transfer it privately to your iPhone. Do not publish or forward it.

In Potatso, choose **… → Scan QR Code** (or **Import via Link/File** and paste the private text link), select the imported **POLAR Link Lab** server, choose **Global** for this short test, allow the VPN configuration and connect. Potatso supports HTTP proxy share links and uses `CONNECT` for every connection, so the lab preview also uses HTTPS. [Potatso's HTTP proxy format](https://www.potatso.com/docs/protocols/http/), [import steps](https://potatso.com/docs/guides/getting-started/).

You still need to install and fully trust the public lab CA profile on iPhone using the AirDrop steps above. Potatso's proxy QR cannot install the CA or bypass an app's certificate pinning. Global mode sends TCP through the Mac proxy; other HTTPS hosts remain encrypted tunnels, and UDP goes direct. Turn off Potatso and remove the CA after testing. This Mac proxy accepts only local private-network clients and is not reachable over mobile data away from this Wi-Fi.
