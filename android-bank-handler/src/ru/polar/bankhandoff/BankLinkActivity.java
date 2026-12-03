package ru.polar.bankhandoff;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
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
        if (id == null) {
            // Exported activities may receive explicit intents from other apps.
            // Never forward unverified input to a browser or another app.
            finish();
            return;
        }
        launch(new Intent(Intent.ACTION_VIEW, Uri.parse(BankUrl.polarUrl(id)))
                .addCategory(Intent.CATEGORY_BROWSABLE));
        finish();
    }

    private void launch(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException ignored) {
            Toast.makeText(this, "Приложение для открытия ссылки не найдено", Toast.LENGTH_LONG).show();
        }
    }
}
