package ru.polar.bankhandoff;

public final class BankUrlTest {
    public static void main(String[] args) {
        String id = "AD000000000000000000000000000001";
        String bd = "BD000000000000000000000000000002";
        String url = "https://abrdirect.ru/c2b/qr/" + id;
        equal(null, BankUrl.identifier(url));
        equal(bd, BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + bd));
        equal(bd, BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + bd + "?sum=1#ignored"));
        equal(bd, BankUrl.identifier("https://ABRDIRECT.RU:443/c2b/qr/" + bd));
        equal(bd, BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + bd + "?type=01&sum=999999#ignored"));
        equal("https://t.me/PolarWallet_bot?startapp=bankqr_abr_" + bd, BankUrl.polarUrl(bd));
        String bankPage = "https://abrdirect.ru/c2b/qr/" + bd;
        equal(bd, BankUrl.sharedIdentifier(bankPage));
        equal(bd, BankUrl.sharedIdentifier("АБ Россия\n" + bankPage));
        equal(null, BankUrl.sharedIdentifier("https://evil.example/" + bd));
        equal(null, BankUrl.sharedIdentifier(bankPage + "\n" + bankPage));
        equal(null, BankUrl.sharedIdentifier("Другая ссылка\nhttps://evil.example/" + bd + "\n" + bankPage));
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
                "https://abrdirect.ru/c2b/qr/CD" + id.substring(2),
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
