package ru.polar.bankhandoff;

import android.content.Intent;
import android.net.Uri;

/** A Telegram Share link leaves chat selection and sending to the user. */
final class Handoff {
    private Handoff() {}

    static Intent intent(String id) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(BankUrl.telegramShareUrl(id)))
                .addCategory(Intent.CATEGORY_BROWSABLE);
    }
}
