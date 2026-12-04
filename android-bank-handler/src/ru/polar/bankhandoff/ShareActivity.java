package ru.polar.bankhandoff;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** Validate Chrome's shared bank URL before opening the same consent as App Links. */
public final class ShareActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent incoming = getIntent();
        if (!Intent.ACTION_SEND.equals(incoming.getAction()) || !"text/plain".equals(incoming.getType())) {
            finish();
            return;
        }
        CharSequence shared = incoming.getCharSequenceExtra(Intent.EXTRA_TEXT);
        String id = BankUrl.sharedIdentifier(shared == null ? null : shared.toString());
        if (id == null) {
            Toast.makeText(this, "Нужна полная ссылка АБ Россия с 32-символьным ID", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        startActivity(Handoff.consentIntent(this, id));
        finish();
    }
}
