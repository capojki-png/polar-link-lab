package ru.polar.bankhandoff;

public final class BankUrlTest {
    public static void main(String[] args) {
        String id = "AD20100I70ETSS1T81DRPU9H1GKHLSMQ";
        String url = "https://abrdirect.ru/c2b/qr/" + id;
        equal(id, BankUrl.identifier(url));
        equal(id, BankUrl.identifier("https://ABRDIRECT.RU:443/c2b/qr/" + id));
        equal(id, BankUrl.identifier(url + "?type=01&sum=999999#ignored"));
        equal("https://t.me/PolarWallet_bot?startapp=bankqr_" + id, BankUrl.polarUrl(id));
        for (String invalid : new String[] {
                "http://abrdirect.ru/c2b/qr/" + id,
                "https://abrdirect.ru.evil.example/c2b/qr/" + id,
                "https://www.abrdirect.ru/c2b/qr/" + id,
                "https://i2.abr.ru/c2b/qr/" + id,
                "bank100000000095://i2.abr.ru/c2b/qr/" + id,
                "https://abrdirect.ru:8443/c2b/qr/" + id,
                "https://name@abrdirect.ru/c2b/qr/" + id,
                url + "/",
                "https://abrdirect.ru/c2b/qr/" + id.toLowerCase(),
                "https://abrdirect.ru/c2b/qr/" + id.substring(0, id.length()-1),
                "https://abrdirect.ru/c2b/qr/BD" + id.substring(2),
                "https://abrdirect.ru/login",
                "https://www.bystrobank.ru/sbp/c2b//BD20100006729KI68FRAG0TSNJUBPB3S",
                null,
        }) equal(null, BankUrl.identifier(invalid));
        System.out.println("Bank URL cases passed");
    }

    private static void equal(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}
