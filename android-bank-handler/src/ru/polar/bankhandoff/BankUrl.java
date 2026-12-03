package ru.polar.bankhandoff;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class BankUrl {
    private static final Pattern PATH = Pattern.compile("^/c2b/qr/([AB]D[A-Z0-9]{30})$");

    private BankUrl() {}

    static String identifier(String raw) {
        if (raw == null) return null;
        try {
            URI uri = new URI(raw);
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !"abrdirect.ru".equalsIgnoreCase(uri.getHost())
                    || (uri.getPort() != -1 && uri.getPort() != 443)
                    || uri.getRawUserInfo() != null) return null;
            // Third-party query/fragment parameters are discarded. The wallet
            // receives only the AD or BD identifier, never a client sum.
            Matcher match = PATH.matcher(uri.getRawPath());
            return match.matches() ? match.group(1) : null;
        } catch (URISyntaxException | NullPointerException ignored) {
            return null;
        }
    }

    static String polarUrl(String id) {
        return "https://t.me/PolarWallet_bot?startapp=bankqr_abr_" + id;
    }
}
