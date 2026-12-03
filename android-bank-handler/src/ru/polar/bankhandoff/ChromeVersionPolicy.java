package ru.polar.bankhandoff;

/** Automatic launch is limited to the exact Chrome build tested with its Incognito UI. */
final class ChromeVersionPolicy {
    static final long VERIFIED_CHROME_VERSION = 636771932L;
    enum Action { NONE, AUTO, CONFIRM }

    private ChromeVersionPolicy() {}

    static Action action(long versionCode, boolean incognitoResourcePresent, boolean incognitoBadgeVisible) {
        if (!incognitoResourcePresent || incognitoBadgeVisible) return Action.NONE;
        return versionCode == VERIFIED_CHROME_VERSION ? Action.AUTO : Action.CONFIRM;
    }
}
