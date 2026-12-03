package ru.polar.bankhandoff;

public final class ChromeTransitionTest {
    public static void main(String[] args) {
        String checkout = "127.0.0.1:8766/checkout-slow";
        String bank = "abrdirect.ru/c2b/qr/BD000000000000000000000000000012";
        ChromeTransition gate = new ChromeTransition();
        no(gate.canOffer(bank, 10), "already-open bank tab");
        no(gate.observeSource(checkout, 10, 1000), "first checkout observation");
        no(gate.canOffer(bank, 10), "checkout was not stable");
        no(gate.observeSource(checkout, 10, 1749), "debounce not elapsed");
        yes(gate.observeSource(checkout, 10, 1750), "stable checkout");
        no(gate.canOffer(bank, 11), "different window");
        yes(gate.canOffer(bank, 10), "same-window navigation");
        gate.handled(bank);
        no(gate.canOffer(bank, 10), "duplicate target");
        gate.observeSource(checkout, 10, 3000);
        gate.observeSource(checkout, 10, 3750);
        gate.clear();
        no(gate.canOffer(bank, 10), "Chrome left foreground");
        no(gate.observeSource("Search or type web address", 10, 5000), "new tab is not a source");
        no(gate.canOffer(bank, 10), "new tab must not arm");
        System.out.println("Chrome transition cases passed");
    }

    private static void yes(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }

    private static void no(boolean value, String reason) {
        if (value) throw new AssertionError(reason);
    }
}
