package ru.polar.bankhandoff;

import java.util.regex.Pattern;

/** In-memory gate: a stable ordinary page must precede the target in one Chrome window. */
final class ChromeTransition {
    static final long SOURCE_STABLE_MS = 750;
    private static final Pattern SOURCE = Pattern.compile(
            "^(?:https?://)?[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*(?::[0-9]{1,5})?(?:[/?#][^\\s]*)?$"
    );
    private String sourceUrl;
    private long sourceSince;
    private int windowId = -1;
    private boolean armed;
    private String handledTarget;

    boolean observeSource(String url, int observedWindowId, long nowMs) {
        if (url == null || !SOURCE.matcher(url).matches() || observedWindowId < 0) {
            clear();
            return false;
        }
        if (windowId != observedWindowId || !url.equals(sourceUrl)) {
            sourceUrl = url;
            sourceSince = nowMs;
            windowId = observedWindowId;
            armed = false;
            return false;
        }
        if (nowMs - sourceSince >= SOURCE_STABLE_MS) armed = true;
        return armed;
    }

    boolean canOffer(String targetUrl, int observedWindowId) {
        return armed && observedWindowId == windowId && targetUrl != null
                && !targetUrl.equals(sourceUrl) && !targetUrl.equals(handledTarget);
    }

    void handled(String targetUrl) {
        handledTarget = targetUrl;
        sourceUrl = null;
        armed = false;
    }

    void clear() {
        sourceUrl = null;
        sourceSince = 0;
        windowId = -1;
        armed = false;
        handledTarget = null;
    }
}
