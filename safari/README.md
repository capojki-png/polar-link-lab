# POLAR Safari handoff (source preview)

This Safari web extension redirects one exact top-level BystroBank SBP URL to the POLAR Telegram Mini App's **read-only purchase review**. It does not pay, read request bodies, store bank traffic, or require Potatso or a trusted proxy certificate. The destination contains the SBP QR identifier, so Telegram receives that identifier when the link opens. The merchant order is not verified by this URL alone; compare the merchant and amount in POLAR before paying.

Supported URL shape:

```text
https://www.bystrobank.ru/sbp/c2b//BD<30 uppercase letters or digits>
```

Other hosts, paths and query strings are not redirected. Browser network rules do not see URL fragments, and browsers may remove an explicit default `:443` port before matching. Neither is a safety boundary. The rule only applies to top-level navigation, not frames or subresources. It applies to matching URLs regardless of whether navigation began with a deliberate tap; disable the extension when you want normal BystroBank navigation. It requires Safari 17 or later because the rule uses `regexSubstitution` ([Safari 17 release notes](https://developer.apple.com/documentation/safari-release-notes/safari-17-release-notes)). Safari must grant website access to both `www.bystrobank.ru` and `t.me` for a redirect ([Apple DNR guide](https://developer.apple.com/documentation/safariservices/blocking-content-with-your-safari-web-extension)).

## Source checks

From this repository root:

```sh
node --test safari/tests/redirect.test.mjs
swift safari/tests/compile-rule.swift  # optional macOS WebKit regex check
```

These tests check the rule text, permissions, and macOS WebKit's regex compiler. They do not prove that Safari will open Telegram on an iPhone.

## Package for iPhone

Install full Xcode on a Mac. Then run:

```sh
xcrun safari-web-extension-packager safari/extension --ios-only --swift --app-name 'POLAR Bank Link Handoff' --bundle-identifier 'app.polarw.banklinkhandoff' --copy-resources --project-location ./safari/xcode
```

Open the generated Xcode project, select your Apple Developer team and run the containing app on the iPhone. Enable the extension in **Settings → Safari → Extensions**, and grant the two website permissions. [Apple's packaging instructions](https://developer.apple.com/documentation/safariservices/packaging-a-web-extension-for-safari) and [device instructions](https://developer.apple.com/documentation/safariservices/running-your-safari-web-extension) cover these steps. Apple says physical device testing requires Apple Developer Program membership; an iOS simulator can be used before joining.

The generated Xcode project is build output and should not be committed until its signing settings and resources have been reviewed. This repository currently contains only the extension source and rule tests. Test with a synthetic ID first and stop at POLAR's review screen; do not press **Продолжить в POLAR** for an invented QR ID. If Safari stays on `t.me` or opens BystroBank, record that behavior before changing the rule. Disabling the extension restores normal bank navigation.
