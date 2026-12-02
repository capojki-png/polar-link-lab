# Safari handoff for a BystroBank SBP link

## Intent

When the owner taps a BystroBank SBP link in Safari, open POLAR's read-only purchase review in the Telegram Mini App. The checkout belongs to another merchant, so the review must not claim that its order, merchant, amount, or payment status is verified. Payment requires separate action in POLAR.

## Approach

Use a user-installed Safari web extension with one static Declarative Net Request rule. Match only a top-level HTTPS navigation to `www.bystrobank.ru/sbp/c2b//` followed by `BD` and exactly 30 uppercase letters or digits, with no trailing path or query. Redirect that navigation to `https://t.me/PolarWallet_bot?startapp=bankqr_<ID>`. The wallet's existing `bankreview` route handles the resulting ID. URL fragments are not visible to network rules.

This avoids a proxy certificate for this Safari flow. Safari requires the user to enable the extension and grant access to the source and destination hosts. No other bank URL is changed. The extension has no background code, storage, request logging, or payment API access. Any matching top-level navigation redirects, even if it did not originate from a deliberate tap. The owner can disable the extension to continue normally in BystroBank.

## Limits

- The observed BystroBank URL is one example; other gateways need separately reviewed rules.
- A browser redirect may reach a Telegram landing page instead of opening the app; the iPhone flow must be tested on a device.
- The bank URL alone does not establish a trusted relationship to the merchant's order. The wallet review and explicit payment confirmation remain necessary.
- Safari 17 or later is required for `regexSubstitution`. Safari's content-rule regex parser does not accept `{30}`, so the static rule spells out the 30 character classes. Packaging and installing on iPhone requires Xcode and Apple signing. This Mac currently has only Command Line Tools, so source and rule tests can be prepared here, but an iPhone build cannot yet be verified.

## Acceptance

The exact synthetic URL redirects with only its ID; near matches, queries, non-HTTPS URLs, subframes, and other hosts do not. The manifest requests only the DNR permission and the two host permissions. The wallet accepts the generated `startapp` payload into `bankreview` without creating a payment on entry. Physical iPhone acceptance additionally requires enabling the packaged extension and observing the Mini App review after tapping a test link.
