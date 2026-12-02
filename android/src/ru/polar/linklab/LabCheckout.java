package ru.polar.linklab;

import java.util.Locale;
import java.util.regex.Pattern;

final class LabCheckout {
    private static final String CHECKOUT =
        "https://bank.lab.polar.test/sbp/c2b//BD000000000000000000000000000001"
        + "?order=order-a&type=02&sum=10000&cur=RUB";
    private static final Pattern LOCAL_NAME =
        Pattern.compile("(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+local");
    private static final Pattern IPV4 = Pattern.compile("(?:[0-9]{1,3}\\.){3}[0-9]{1,3}");
    private static final Pattern PORT = Pattern.compile("[0-9]{1,5}");

    final String host;
    final int port;

    private LabCheckout(String host, int port) {
        this.host = host;
        this.port = port;
    }

    static LabCheckout parse(String inputHost, String inputPort) {
        String host = inputHost.trim().toLowerCase(Locale.ROOT);
        String portText = inputPort.trim();
        if (!PORT.matcher(portText).matches() || !isLocalHost(host)) {
            throw new IllegalArgumentException("Invalid lab endpoint");
        }
        int port = Integer.parseInt(portText);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid lab port");
        }
        return new LabCheckout(host, port);
    }

    String checkoutUrl() {
        return CHECKOUT;
    }

    private static boolean isLocalHost(String host) {
        if (host.length() <= 253 && LOCAL_NAME.matcher(host).matches()) {
            return true;
        }
        if (!IPV4.matcher(host).matches()) {
            return false;
        }
        String[] parts = host.split("\\.");
        int[] octets = new int[4];
        for (int i = 0; i < parts.length; i++) {
            octets[i] = Integer.parseInt(parts[i]);
            if (octets[i] > 255 || (parts[i].length() > 1 && parts[i].startsWith("0"))) {
                return false;
            }
        }
        return octets[0] == 10
            || (octets[0] == 172 && octets[1] >= 16 && octets[1] <= 31)
            || (octets[0] == 192 && octets[1] == 168);
    }
}
