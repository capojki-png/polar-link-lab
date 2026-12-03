package ru.polar.bankhandoff;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;

/** Optional Chrome-only handoff. No page content, network, clipboard, or URL history is read. */
public final class ChromeLinkService extends AccessibilityService {
    static final String PREFERENCES = "chrome-link";
    static final String ENABLED = "enabled";
    private static final String CHROME = "com.android.chrome";
    private static final String URL_BAR = "com.android.chrome:id/url_bar";
    private static final String SECURE_ICON = "com.android.chrome:id/location_bar_status_icon";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String lastOpenedUrl;
    private String pendingUrl;
    private Runnable pendingCheck;

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!getSharedPreferences(PREFERENCES, MODE_PRIVATE).getBoolean(ENABLED, false)
                || event == null || !CHROME.equals(String.valueOf(event.getPackageName()))) {
            cancelPending();
            return;
        }
        Observation observation = observeChrome();
        if (observation == null) { cancelPending(); return; }
        if (observation.id == null) {
            cancelPending();
            if (observation.url != null && !observation.url.isEmpty()
                    && !observation.url.equals(lastOpenedUrl)) lastOpenedUrl = null;
            return;
        }
        if (observation.url.equals(lastOpenedUrl) || observation.url.equals(pendingUrl)) return;
        cancelPending();
        pendingUrl = observation.url;
        pendingCheck = () -> {
            String expected = pendingUrl;
            Observation current = getSharedPreferences(PREFERENCES, MODE_PRIVATE).getBoolean(ENABLED, false)
                    ? observeChrome() : null;
            cancelPending();
            if (current == null || current.id == null || !current.url.equals(expected)
                    || current.url.equals(lastOpenedUrl)) return;
            lastOpenedUrl = current.url;
            Intent wallet = new Intent(Intent.ACTION_VIEW, Uri.parse(BankUrl.polarUrl(current.id)));
            wallet.addCategory(Intent.CATEGORY_BROWSABLE);
            wallet.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(wallet); } catch (RuntimeException ignored) { lastOpenedUrl = null; }
        };
        handler.postDelayed(pendingCheck, 750);
    }

    private Observation observeChrome() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !CHROME.equals(String.valueOf(root.getPackageName()))) return null;
        List<AccessibilityNodeInfo> bars = root.findAccessibilityNodeInfosByViewId(URL_BAR);
        List<AccessibilityNodeInfo> icons = root.findAccessibilityNodeInfosByViewId(SECURE_ICON);
        if (bars == null || bars.size() != 1 || icons == null || icons.size() != 1) return null;
        AccessibilityNodeInfo bar = bars.get(0), icon = icons.get(0);
        if (!bar.isVisibleToUser() || bar.isFocused() || !icon.isVisibleToUser()) return null;
        CharSequence text = bar.getText(), label = icon.getContentDescription();
        String visibleUrl = text == null ? null : text.toString();
        String id = ChromeUrl.identifier(visibleUrl, label == null ? null : label.toString());
        return new Observation(visibleUrl, id);
    }

    private void cancelPending() {
        if (pendingCheck != null) handler.removeCallbacks(pendingCheck);
        pendingCheck = null;
        pendingUrl = null;
    }

    @Override public void onInterrupt() { cancelPending(); }

    private static final class Observation {
        final String url;
        final String id;
        Observation(String url, String id) { this.url = url; this.id = id; }
    }
}
