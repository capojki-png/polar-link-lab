package ru.polar.bankhandoff;

public final class ChromeVersionPolicyTest {
    public static void main(String[] args) {
        equal(ChromeVersionPolicy.Action.AUTO,
                ChromeVersionPolicy.action(636771932L, true, false));
        equal(ChromeVersionPolicy.Action.CONFIRM,
                ChromeVersionPolicy.action(999999999L, true, false));
        equal(ChromeVersionPolicy.Action.NONE,
                ChromeVersionPolicy.action(999999999L, false, false));
        equal(ChromeVersionPolicy.Action.NONE,
                ChromeVersionPolicy.action(636771932L, true, true));
        equal(ChromeVersionPolicy.Action.NONE,
                ChromeVersionPolicy.action(999999999L, true, true));
        System.out.println("Chrome version policy cases passed");
    }

    private static void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
    }
}
