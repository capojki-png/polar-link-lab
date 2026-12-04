package ru.polar.bankhandoff;

import android.content.Context;
import android.content.Intent;

/** One local consent route and one explicit user-triggered share payload. */
final class Handoff {
    private Handoff() {}

    static Intent consentIntent(Context context, String id) {
        BankUrl.candidateQrUrl(id);
        return new Intent(context, ConsentActivity.class).putExtra(ConsentActivity.EXTRA_ID, id);
    }

    static Intent shareIntent(String id) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, BankUrl.candidateQrUrl(id));
        return Intent.createChooser(send, "Выберите Telegram и @PolarWallet_bot");
    }
}
