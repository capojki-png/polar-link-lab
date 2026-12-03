package ru.polar.bankhandoff;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Chrome omits https:// in its unfocused URL bar; require its secure-connection indicator too. */
final class ChromeUrl {
    private static final Pattern EXACT = Pattern.compile(
            "^(?:https://)?abrdirect\\.ru/c2b/qr/(BD[A-Z0-9]{30})$");

    private ChromeUrl() {}

    static String identifier(String visibleUrl, String securityLabel) {
        // Only labels observed on this Chrome build in English and Russian are accepted.
        // Unknown labels fail closed. Never infer HTTPS from the URL text alone.
        if (!("Connection is secure".equals(securityLabel)
                || "Подключение защищено".equals(securityLabel)) || visibleUrl == null) return null;
        Matcher match = EXACT.matcher(visibleUrl);
        return match.matches() ? match.group(1) : null;
    }
}
