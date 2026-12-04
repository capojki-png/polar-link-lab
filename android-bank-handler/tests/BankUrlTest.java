package ru.polar.bankhandoff;

public final class BankUrlTest {
    public static void main(String[] args) {
        String id = "AD000000000000000000000000000001";
        String bd = "BD000000000000000000000000000002";
        String other = "XZ000000000000000000000000000003";
        String url = "https://abrdirect.ru/c2b/qr/" + id;
        equal(id, BankUrl.identifier(url));
        equal(other, BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + other));
        equal("00000000000000000000000000000000", BankUrl.identifier(
                "https://abrdirect.ru/c2b/qr/00000000000000000000000000000000"));
        equal("https://qr.nspk.ru/" + id, BankUrl.candidateQrUrl(id));
        equal("https://qr.nspk.ru/" + bd, BankUrl.candidateQrUrl(bd));
        equal("https://qr.nspk.ru/" + other, BankUrl.candidateQrUrl(other));
        shareCarriesOnlyCandidate(id);
        shareCarriesOnlyCandidate(bd);
        shareCarriesOnlyCandidate(other);
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        for (int first = 0; first < alphabet.length(); first++) {
            for (int second = 0; second < alphabet.length(); second++) {
                String candidate = "" + alphabet.charAt(first) + alphabet.charAt(second)
                        + "000000000000000000000000000000";
                equal(candidate, BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + candidate));
                equal("https://qr.nspk.ru/" + candidate, BankUrl.candidateQrUrl(candidate));
                shareCarriesOnlyCandidate(candidate);
            }
        }
        equal(bd, BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + bd));
        equal(bd, BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + bd + "?sum=1#ignored"));
        equal(bd, BankUrl.identifier("https://ABRDIRECT.RU:443/c2b/qr/" + bd));
        equal(bd, BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + bd + "?type=01&sum=999999#ignored"));
        equal("https://qr.nspk.ru/" + bd, BankUrl.candidateQrUrl(BankUrl.identifier(
                "https://abrdirect.ru/c2b/qr/" + bd + "?sum=999999&type=01#ignored")));
        shareCarriesOnlyCandidate(BankUrl.identifier(
                "https://abrdirect.ru/c2b/qr/" + bd + "?sum=999999&type=01#ignored"));
        for (String invalidId : new String[] {null, "",
                bd.toLowerCase(), bd.substring(0, bd.length() - 1), bd + "9", bd + "&text=evil"}) {
            throwsInvalidId(invalidId);
        }
        String bankPage = "https://abrdirect.ru/c2b/qr/" + bd;
        equal(bd, BankUrl.sharedIdentifier(bankPage));
        equal(bd, BankUrl.sharedIdentifier("АБ Россия\n" + bankPage));
        equal(id, BankUrl.sharedIdentifier(url));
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
                "https://abrdirect.ru/c2b/qr/" + id.substring(0, id.length()-1) + "-",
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

    private static void throwsInvalidId(String id) {
        boolean candidateRejected = false;
        boolean shareRejected = false;
        try {
            BankUrl.candidateQrUrl(id);
        } catch (IllegalArgumentException expected) {
            candidateRejected = true;
        }
        try {
            BankUrl.telegramShareUrl(id);
        } catch (IllegalArgumentException expected) {
            shareRejected = true;
        }
        if (!candidateRejected || !shareRejected)
            throw new AssertionError("Malformed ID was accepted for QR candidate or share");
    }

    private static void shareCarriesOnlyCandidate(String id) {
        String link = BankUrl.telegramShareUrl(id);
        if (!link.startsWith("https://t.me/share/url?url=https%3A%2F%2Fqr.nspk.ru%2F" + id + "&text="))
            throw new AssertionError("Unexpected Telegram share URL: " + link);
        if (link.contains("sum=") || link.contains("type=") || link.contains("start=sbp_"))
            throw new AssertionError("Unexpected payment parameters in Telegram share URL");
    }
}
