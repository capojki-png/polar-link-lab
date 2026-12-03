package ru.polar.bankhandoff;

public final class BankUrlTest {
    public static void main(String[] args) {
        String id = "BD20100006729KI68FRAG0TSNJUBPB3S";
        String url = "https://www.bystrobank.ru/sbp/c2b//" + id;
        equal(id, BankUrl.identifier(url));
        equal(id, BankUrl.identifier("https://WWW.BYSTROBANK.RU:443/sbp/c2b//" + id));
        equal(id, BankUrl.identifier(url + "?type=01&sum=999999#ignored"));
        equal("https://t.me/PolarWallet_bot?startapp=bankqr_" + id, BankUrl.polarUrl(id));
        for (String invalid : new String[] {
                "http://www.bystrobank.ru/sbp/c2b//" + id,
                "https://www.bystrobank.ru.evil.example/sbp/c2b//" + id,
                "https://www.bystrobank.ru:8443/sbp/c2b//" + id,
                "https://name@www.bystrobank.ru/sbp/c2b//" + id,
                url + "/",
                "https://www.bystrobank.ru/sbp/c2b//" + id.toLowerCase(),
                "https://www.bystrobank.ru/sbp/c2b//" + id.substring(0, id.length()-1),
                "https://www.bystrobank.ru/login",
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
