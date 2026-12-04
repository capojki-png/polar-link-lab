package ru.polar.bankhandoff;

public final class ChromeUrlTest {
    public static void main(String[] args) {
        String bd = "BD000000000000000000000000000012";
        String ad = "AD000000000000000000000000000012";
        String visible = "abrdirect.ru/c2b/qr/" + bd;
        equal(bd, ChromeUrl.identifier(visible, "Connection is secure"));
        equal(bd, ChromeUrl.identifier("https://" + visible, "Connection is secure"));
        equal(bd, ChromeUrl.identifier(visible, "Подключение защищено"));
        equal(ad, ChromeUrl.identifier("abrdirect.ru/c2b/qr/" + ad, "Connection is secure"));
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        for (int first = 0; first < alphabet.length(); first++) {
            for (int second = 0; second < alphabet.length(); second++) {
                String candidate = "" + alphabet.charAt(first) + alphabet.charAt(second)
                        + "000000000000000000000000000000";
                equal(candidate, ChromeUrl.identifier("abrdirect.ru/c2b/qr/" + candidate,
                        "Connection is secure"));
            }
        }
        for (String invalid : new String[] {
                "abrdirect.ru/c2b/qr/" + ad.substring(0, ad.length() - 1),
                "abrdirect.ru/c2b/qr/" + bd + "?sum=1",
                "abrdirect.ru/c2b/qr/" + bd + "#fragment",
                "www.abrdirect.ru/c2b/qr/" + bd,
                "abrdirect.ru.evil.example/c2b/qr/" + bd,
                "http://" + visible,
                "https://name@" + visible,
                visible + "/",
                visible.toLowerCase(),
                " " + visible,
                null,
        }) equal(null, ChromeUrl.identifier(invalid, "Connection is secure"));
        for (String unsafe : new String[] {"Not secure", "Connection is not secure", "", null})
            equal(null, ChromeUrl.identifier(visible, unsafe));
        equal(null, ChromeUrl.identifier(visible, "Не защищено"));
        System.out.println("Chrome URL cases passed");
    }

    private static void equal(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}
