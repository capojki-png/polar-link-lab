package ru.polar.bankhandoff;

import android.content.Intent;
import android.net.Uri;

/** A bot deep link carries only an unverified ABR wrapper identifier. */
final class Handoff {
    private Handoff() {}

    static Intent intent(String id) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(BankUrl.telegramStartUrl(id)))
                .addCategory(Intent.CATEGORY_BROWSABLE);
    }
}
