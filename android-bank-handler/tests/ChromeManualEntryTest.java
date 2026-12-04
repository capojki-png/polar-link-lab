package ru.polar.bankhandoff;

public final class ChromeManualEntryTest {
    private static final String AD = "AD000000000000000000000000000001";
    private static final String BD = "BD000000000000000000000000000001";
    private static final String OTHER = "ZZ000000000000000000000000000001";
    private static final String URL = "https://abrdirect.ru/c2b/qr/" + AD;

    public static void main(String[] args) {
        ChromeManualEntry gate = new ChromeManualEntry();
        no(gate.canConfirm(AD, 7, 1000), "no input");
        no(gate.observeFocused("http://abrdirect.ru/c2b/qr/" + AD, 7, 1000), "HTTPS required");
        no(gate.observeFocused(URL + "?sum=1", 7, 1000), "no query on typed URL");
        no(gate.observeFocused(URL + "/", 7, 1000), "exact path required");
        no(gate.observeFocused("https://evil.example/c2b/qr/" + AD, 7, 1000), "exact host required");
        yes(gate.observeFocused("https://abrdirect.ru/c2b/qr/" + BD, 7, 1000), "BD manual input needs confirmation");
        yes(gate.canConfirm(BD, 7, 1100), "BD target can be handed to Telegram");
        yes(gate.observeFocused("https://abrdirect.ru/c2b/qr/" + OTHER, 7, 1000), "other IDs need confirmation");
        yes(gate.canConfirm(OTHER, 7, 1100), "other target can be handed to Telegram");
        gate.clear();
        yes(gate.observeFocused(URL, 7, 1000), "exact AD input");
        no(gate.canConfirm(AD, 8, 1200), "different window");
        no(gate.canConfirm("AD000000000000000000000000000002", 7, 1200), "different target");
        no(gate.canConfirm(AD, 7, 999), "clock reversal");
        yes(gate.canConfirm(AD, 7, 16000), "inclusive timeout");
        no(gate.canConfirm(AD, 7, 16001), "expired input");
        gate.clear();
        yes(gate.observeFocused(URL, 7, 2000), "retype exact AD");
        yes(gate.canConfirm(AD, 7, 2750), "same protected target");
        gate.handled();
        no(gate.canConfirm(AD, 7, 2800), "no repeat without new input");
        yes(gate.observeFocused(URL, 7, 3000), "explicit new input can rearm");
        yes(gate.observeFocused(URL, 7, 4000), "repeated focused event renews typed candidate");
        yes(gate.canConfirm(AD, 7, 19000), "renewed candidate remains valid");
        no(gate.canConfirm(AD, 7, 19001), "renewed candidate still expires");
        no(gate.observeFocused("https://abrdirect.ru/c2b/qr/AD00000000000000000000000000000", 7, 20000), "partial edit clears candidate");
        no(gate.canConfirm(AD, 7, 20100), "partial edit cannot hand off");
        yes(gate.observeFocused(URL, 7, 21000), "candidate can be entered again");
        gate.clear();
        no(gate.canConfirm(AD, 7, 21100), "leaving Chrome cancels pending input");
        System.out.println("Chrome manual entry cases passed");
    }

    private static void yes(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }
    private static void no(boolean value, String reason) {
        if (value) throw new AssertionError(reason);
    }
}
