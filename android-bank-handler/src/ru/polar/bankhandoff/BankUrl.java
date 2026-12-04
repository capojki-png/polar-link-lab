package ru.polar.bankhandoff;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.URISyntaxException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class BankUrl {
    private static final Pattern PATH = Pattern.compile("^/c2b/qr/([A-Z0-9]{32})$");
    private static final Pattern ID = Pattern.compile("^[A-Z0-9]{32}$");

    private BankUrl() {}

    static String identifier(String raw) {
        if (raw == null) return null;
        try {
            URI uri = new URI(raw);
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !"abrdirect.ru".equalsIgnoreCase(uri.getHost())
                    || (uri.getPort() != -1 && uri.getPort() != 443)
                    || uri.getRawUserInfo() != null) return null;
            // Third-party query/fragment parameters are discarded. Never use
            // their values as a payment amount or a route selector.
            Matcher match = PATH.matcher(uri.getRawPath());
            return match.matches() ? match.group(1) : null;
        } catch (URISyntaxException | NullPointerException ignored) {
            return null;
        }
    }

    static String candidateQrUrl(String id) {
        if (id == null || !ID.matcher(id).matches()) throw new IllegalArgumentException("Invalid ABR identifier");
        // A matching wrapper ID alone does not establish a registered QR or its order.
        return "https://qr.nspk.ru/" + id;
    }

    static String telegramShareUrl(String id) {
        String candidate = candidateQrUrl(id);
        String warning = "QR-кандидат: сверьте получателя, сумму и заказ в POLAR.";
        try {
            return "https://t.me/share/url?url=" + URLEncoder.encode(candidate, "UTF-8")
                    + "&text=" + URLEncoder.encode(warning, "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }

    static String sharedIdentifier(String text) {
        if (text == null || text.length() > 2048) return null;
        String[] lines = text.trim().replace("\r\n", "\n").split("\n", -1);
        if (lines.length < 1 || lines.length > 2) return null;
        if (lines.length == 2 && (lines[0].trim().isEmpty() || lines[0].contains("://"))) return null;
        return identifier(lines[lines.length - 1].trim());
    }
}
