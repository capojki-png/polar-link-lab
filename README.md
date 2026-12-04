# POLAR Link Lab

Open-source link handoff experiments. This repository contains a [user-selected Android link handler for ABR Direct](android-bank-handler/README.md), the earlier [Android lab setup app](android/README.md), a [Mac proxy with an iPhone certificate profile generator](proxy/README.md), and [Safari extension source](safari/README.md) for an earlier narrow BystroBank handoff experiment.

The original lab proxy recognizes only `.test` domains, compares a synthetic QR identifier with a local test order, and opens an inert preview marked **ТЕСТ · СПИСАНИЯ НЕТ**. A separate [local bank proxy probe](proxy/BANK-HANDOFF.md) tests the earlier BystroBank path. The Android RC14 recognizes exact `abrdirect.ru/c2b/qr/<ID32>` links for every uppercase alphanumeric ID, warns that `qr.nspk.ru/<ID>` is an unverified candidate, and opens Android's Share screen only after a user tap. The user must choose Telegram and the POLAR bot, then send manually. This does not establish a payment. The Safari extension source is not packaged or installed here.

## What to try

For the Android link handoff, build [POLAR Link](android-bank-handler/README.md), then explicitly select `abrdirect.ru` in Android's **Open by default** settings. A Chrome navigation performed without a fresh user gesture may stay in the browser; its Share action can send the full bank URL to POLAR Link. This path does not use a proxy or certificate. A payment must separately verify the real QR, merchant, amount, and order before user confirmation.

For the original isolated lab:

1. Run the proxy on a trusted local network using [the proxy instructions](proxy/README.md).
2. On Android, build and install [the client](android/README.md), then configure the network proxy and public lab CA manually.
3. On iPhone, install the generated public CA profile and either configure the Wi-Fi proxy manually or scan a private Potatso QR made with `proxy/potatso_link.py`, then open the synthetic test link from the proxy README.
4. After the test, stop the proxy and remove proxy/CA trust from the device.

The lab demonstrates browser interception on compatible clients; it cannot promise capture from every app. No CA private key, proxy password, or personal payment URL is included in this repository. A production payment flow needs a trusted order-to-QR/merchant/amount binding and a separate review of partner and platform requirements.

Licensed under Apache-2.0; see [LICENSE](LICENSE).
