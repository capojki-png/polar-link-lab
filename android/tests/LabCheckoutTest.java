package ru.polar.linklab;

public final class LabCheckoutTest {
    public static void main(String[] args) {
        expectEndpoint(" 192.168.11.20 ", " 8787 ", "192.168.11.20", 8787);
        expectEndpoint("10.0.2.2", "1", "10.0.2.2", 1);
        expectEndpoint("172.31.0.1", "65535", "172.31.0.1", 65535);
        expectEndpoint("POLAR-LAB.local", "8080", "polar-lab.local", 8080);
        expectInvalid("", "");
        expectInvalid("192.168.1.2", "");
        expectInvalid("", "8787");
        expectInvalid("192.168.1.2", "0");
        expectInvalid("192.168.1.2", "65536");
        expectInvalid("192.168.1.2", "+8080");
        expectInvalid("192.168.1.2", "88888");
        expectInvalid("192.168.1.2", "8e3");
        expectInvalid("192.168.1.02", "8080");
        expectInvalid("192.168.1.256", "8080");
        expectInvalid("203.0.113.11", "8080");
        expectInvalid("172.32.0.1", "8080");
        expectInvalid("https://192.168.1.2", "8080");
        expectInvalid("192.168.1.2:8080", "8080");
        expectInvalid("someone@192.168.1.2", "8080");
        expectInvalid("192.168.1.2/path", "8080");
        expectInvalid("example.com", "8080");
        expectInvalid("bad-.local", "8080");
        expectInvalid("safe.local.evil.example", "8080");
        System.out.println("Java endpoint cases passed");
    }

    private static void expectEndpoint(String inputHost, String inputPort, String expectedHost, int expectedPort) {
        LabCheckout endpoint = LabCheckout.parse(inputHost, inputPort);
        if (!expectedHost.equals(endpoint.host) || endpoint.port != expectedPort) {
            throw new AssertionError("Unexpected endpoint");
        }
        String expected = "https://bank.lab.polar.test/sbp/c2b//BD000000000000000000000000000001?order=order-a&type=02&sum=10000&cur=RUB";
        if (!expected.equals(endpoint.checkoutUrl())) {
            throw new AssertionError("Checkout target is not the fixed synthetic URL");
        }
    }

    private static void expectInvalid(String host, String port) {
        try {
            LabCheckout.parse(host, port).checkoutUrl();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Accepted invalid endpoint: " + host + ":" + port);
    }
}
