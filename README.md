# POLAR Link Lab

Open-source link handoff experiments. This repository contains an [Android setup app](android/README.md), a [Mac proxy with an iPhone certificate profile generator](proxy/README.md), and [Safari extension source](safari/README.md) for a narrow BystroBank-to-POLAR review handoff.

The proxy recognizes only `.test` lab domains, compares a synthetic QR identifier with a local test order, and opens an inert preview marked **ТЕСТ · СПИСАНИЯ НЕТ**. It does not process a real payment, call POLAR Wallet's payment API, or redirect a real bank. The separate Safari extension source is not packaged or installed here; it targets one real bank URL shape and routes to POLAR's read-only review, where payment still requires further action.

## What to try

1. Run the proxy on a trusted local network using [the proxy instructions](proxy/README.md).
2. On Android, build and install [the client](android/README.md), then configure the network proxy and public lab CA manually.
3. On iPhone, install the generated public CA profile and either configure the Wi-Fi proxy manually or scan a private Potatso QR made with `proxy/potatso_link.py`, then open the synthetic test link from the proxy README.
4. After the test, stop the proxy and remove proxy/CA trust from the device.

The lab demonstrates browser interception on compatible clients; it cannot promise capture from every app. No CA private key, proxy password, or personal payment URL is included in this repository. A production payment flow needs a trusted order-to-QR/merchant/amount binding and a separate review of partner and platform requirements.

Licensed under Apache-2.0; see [LICENSE](LICENSE).
