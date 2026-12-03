package ru.polar.bankhandoff;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;

/** Chrome address-bar observer; other app events only clear in-memory state. */
public final class ChromeLinkService extends AccessibilityService {
    static final String PREFERENCES = "chrome-link";
    static final String ENABLED = "enabled";
    private static final String CHROME = "com.android.chrome";
    // The Incognito badge and URL-bar semantics were verified on this exact build.
    private static final long VERIFIED_CHROME_VERSION = 636771932L;
    private static final String URL_BAR = "com.android.chrome:id/url_bar";
    private static final String SECURE_ICON = "com.android.chrome:id/location_bar_status_icon";
    private static final String INCOGNITO_BADGE = "com.android.chrome:id/location_bar_incognito_badge";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ChromeTransition transition = new ChromeTransition();
    private Runnable pendingSourceCheck;
    private Runnable pendingTargetCheck;

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!enabled() || event == null || !CHROME.equals(String.valueOf(event.getPackageName()))) {
            clear();
            return;
        }
        handle(observeChrome());
    }

    private void handle(Observation observation) {
        if (observation == null) { clear(); return; }
        if (observation.id == null) {
            cancelTarget();
            boolean armed = transition.observeSource(observation.url, observation.windowId,
                    SystemClock.elapsedRealtime());
            if (armed) { cancelSource(); return; }
            if (pendingSourceCheck == null) {
                String source = observation.url;
                int window = observation.windowId;
                pendingSourceCheck = () -> {
                    pendingSourceCheck = null;
                    Observation current = enabled() ? observeChrome() : null;
                    if (current == null) { clear(); return; }
                    if (current.id == null && source != null && source.equals(current.url)
                            && window == current.windowId) {
                        transition.observeSource(current.url, current.windowId,
                                SystemClock.elapsedRealtime());
                    } else clear();
                };
                handler.postDelayed(pendingSourceCheck, ChromeTransition.SOURCE_STABLE_MS);
            }
            return;
        }
        cancelSource();
        if (!transition.canOffer(observation.url, observation.windowId)) { cancelTarget(); return; }
        if (pendingTargetCheck != null) return;
        String target = observation.url;
        int window = observation.windowId;
        pendingTargetCheck = () -> {
            pendingTargetCheck = null;
            Observation current = enabled() ? observeChrome() : null;
            if (current == null || current.id == null || !target.equals(current.url)
                    || window != current.windowId || !transition.canOffer(target, window)) {
                clear();
                return;
            }
            transition.handled(target);
            Intent wallet = new Intent(Intent.ACTION_VIEW, Uri.parse(BankUrl.polarUrl(current.id)));
            wallet.addCategory(Intent.CATEGORY_BROWSABLE);
            wallet.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(wallet); } catch (RuntimeException ignored) { clear(); }
        };
        handler.postDelayed(pendingTargetCheck, 750);
    }

    private boolean enabled() {
        return getSharedPreferences(PREFERENCES, MODE_PRIVATE).getBoolean(ENABLED, false);
    }

    private Observation observeChrome() {
        try {
            if (getPackageManager().getPackageInfo(CHROME, 0).getLongVersionCode()
                    != VERIFIED_CHROME_VERSION) return null;
        } catch (PackageManager.NameNotFoundException | RuntimeException ignored) { return null; }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !CHROME.equals(String.valueOf(root.getPackageName()))) return null;
        List<AccessibilityNodeInfo> badges = root.findAccessibilityNodeInfosByViewId(INCOGNITO_BADGE);
        if (badges == null) return null;
        for (AccessibilityNodeInfo badge : badges) {
            if (badge.isVisibleToUser()) return null; // No service prompt in known Incognito UI.
        }
        List<AccessibilityNodeInfo> bars = root.findAccessibilityNodeInfosByViewId(URL_BAR);
        List<AccessibilityNodeInfo> icons = root.findAccessibilityNodeInfosByViewId(SECURE_ICON);
        if (bars == null || bars.size() != 1 || icons == null || icons.size() != 1) return null;
        AccessibilityNodeInfo bar = bars.get(0), icon = icons.get(0);
        if (!bar.isVisibleToUser() || bar.isFocused() || !icon.isVisibleToUser()) return null;
        CharSequence text = bar.getText(), label = icon.getContentDescription();
        String visibleUrl = text == null ? null : text.toString();
        String id = ChromeUrl.identifier(visibleUrl, label == null ? null : label.toString());
        return new Observation(visibleUrl, id, root.getWindowId());
    }

    private void cancelSource() {
        if (pendingSourceCheck != null) handler.removeCallbacks(pendingSourceCheck);
        pendingSourceCheck = null;
    }

    private void cancelTarget() {
        if (pendingTargetCheck != null) handler.removeCallbacks(pendingTargetCheck);
        pendingTargetCheck = null;
    }

    private void clear() {
        cancelSource();
        cancelTarget();
        transition.clear();
    }

    @Override public void onInterrupt() { clear(); }
    @Override protected void onServiceConnected() { clear(); }

    private static final class Observation {
        final String url;
        final String id;
        final int windowId;
        Observation(String url, String id, int windowId) {
            this.url = url;
            this.id = id;
            this.windowId = windowId;
        }
    }
}
