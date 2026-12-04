package ru.polar.bankhandoff;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A short-lived, read-only gate for exact non-BD URLs entered into Chrome's focused URL bar. */
final class ChromeManualEntry {
    static final long MAX_AGE_MS = 15000;
    private static final Pattern EXACT = Pattern.compile(
            "^https://abrdirect\\.ru/c2b/qr/([A-Z0-9]{32})$");
    private String id;
    private int windowId = -1;
    private long typedAt;

    boolean observeFocused(String text, int observedWindowId, long nowMs) {
        clear();
        if (text == null || observedWindowId < 0) return false;
        Matcher match = EXACT.matcher(text);
        if (!match.matches()) return false;
        String candidate = match.group(1);
        if (BankUrl.route(candidate) != BankUrl.Route.READ_ONLY_REVIEW) return false;
        id = candidate;
        windowId = observedWindowId;
        typedAt = nowMs;
        return true;
    }

    boolean canConfirm(String targetId, int observedWindowId, long nowMs) {
        return id != null && id.equals(targetId) && observedWindowId == windowId
                && nowMs >= typedAt && nowMs - typedAt <= MAX_AGE_MS;
    }

    boolean isPending(long nowMs) {
        return id != null && nowMs >= typedAt && nowMs - typedAt <= MAX_AGE_MS;
    }

    void handled() { clear(); }

    void clear() {
        id = null;
        windowId = -1;
        typedAt = 0;
    }
}
