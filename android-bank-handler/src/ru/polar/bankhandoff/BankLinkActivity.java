package ru.polar.bankhandoff;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.verify.domain.DomainVerificationManager;
import android.content.pm.verify.domain.DomainVerificationUserState;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

public final class BankLinkActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Intent.ACTION_VIEW.equals(getIntent().getAction())) {
            finish();
            return;
        }
        String raw = getIntent().getDataString();
        String id = BankUrl.identifier(raw);
        if (id == null || !linkHandlingEnabled()) {
            // Exported activities may receive explicit intents from other apps.
            // Never forward unverified input to a browser or another app.
            finish();
            return;
        }
        launch(new Intent(Intent.ACTION_VIEW, Uri.parse(BankUrl.telegramDraftUrl(id)))
                .addCategory(Intent.CATEGORY_BROWSABLE));
        finish();
    }

    private boolean linkHandlingEnabled() {
        try {
            DomainVerificationManager manager = getSystemService(DomainVerificationManager.class);
            DomainVerificationUserState state = manager.getDomainVerificationUserState(getPackageName());
            if (state == null || !state.isLinkHandlingAllowed()) return false;
            Integer hostState = state.getHostToStateMap().get("abrdirect.ru");
            return hostState != null && (hostState == DomainVerificationUserState.DOMAIN_STATE_SELECTED
                    || hostState == DomainVerificationUserState.DOMAIN_STATE_VERIFIED);
        } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
            return false;
        }
    }

    private void launch(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException ignored) {
            Toast.makeText(this, "Приложение для открытия ссылки не найдено", Toast.LENGTH_LONG).show();
        }
    }
}
