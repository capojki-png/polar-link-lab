package ru.polar.bankhandoff;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/** One route decision for App Links, Chrome recognition and Share. */
final class Handoff {
    private Handoff() {}

    static Intent intent(Context context, String id) {
        if (BankUrl.route(id) == BankUrl.Route.TELEGRAM_QR_DRAFT) {
            return new Intent(Intent.ACTION_VIEW, Uri.parse(BankUrl.telegramDraftUrl(id)))
                    .addCategory(Intent.CATEGORY_BROWSABLE);
        }
        return new Intent(context, ReviewActivity.class).putExtra(ReviewActivity.EXTRA_ID, id);
    }
}
