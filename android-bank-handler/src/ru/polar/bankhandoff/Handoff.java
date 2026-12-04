package ru.polar.bankhandoff;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/** One route decision for App Links, Chrome recognition and Share. */
final class Handoff {
    private Handoff() {}

    static Intent intent(Context context, String id) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(BankUrl.telegramStartUrl(id)))
                .addCategory(Intent.CATEGORY_BROWSABLE);
    }
}
