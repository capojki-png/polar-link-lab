# POLAR Link for Android (test build)

This open-source Android 12+ app handles a **user-selected** `www.bystrobank.ru` web link. It accepts a `https://www.bystrobank.ru/sbp/c2b//BD[A-Z0-9]{30}` path and opens `https://t.me/PolarWallet_bot?startapp=bankqr_<BD ID>`. Query and fragment data are discarded. It does not read bank pages, run a VPN, install a CA, or request network permissions. It never creates or confirms a payment itself.

The BD identifier is sent to Telegram/POLAR when a matching link is opened. POLAR must independently obtain and show the cashier's recipient and amount before a separate confirmation. The wallet/API release needed for that flow has its own acceptance and deployment gates; this APK alone is not a production payment product.

## Install and enable on Android 12+

1. Install a signed build and open **POLAR Link**.
2. Tap **Включить или отключить переход**. Keep **Open supported links** on, tap **Add link**, select `www.bystrobank.ru`, and confirm **Add**. Android cannot verify this third-party domain for POLAR automatically; this is the user's explicit association.
3. Open an exact matching test URL from Chrome, Messages, or another app that dispatches web links through Android. To stop the handoff, return to **Open by default** and turn **Open supported links** off.

The Android intent resolver handles clicked links. The handler also checks the user's domain association before acting on an explicit intent, so turning **Open supported links** off stops the handoff. Some embedded WebViews, apps that force their own browser, or first-party verified link handlers may not dispatch the link to POLAR. The app cannot guarantee capture from every app. Pasting a URL into an existing browser tab is a separate navigation path and must be tested per browser.

## Build

The project uses the existing Android SDK 34 and JDK 17+ layout described in `../android/README.md`:

```sh
./build.sh --unsigned
javac --release 8 -d build/test-classes src/ru/polar/bankhandoff/BankUrl.java tests/BankUrlTest.java
java -cp build/test-classes ru.polar.bankhandoff.BankUrlTest
```

The output is `build/polar-bank-handoff-unsigned.apk`. Sign it with a private release key stored outside the repository. The local Android 15 emulator proof used a separate **test** signing key; the resulting APK is not a customer release. Source and license: [Apache-2.0](../LICENSE).
