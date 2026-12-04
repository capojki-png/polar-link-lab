package ru.polar.bankhandoff;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** A Share action covers browser redirects that never leave Chrome. */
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
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 40, 28, 28);
        root.setBackgroundColor(Color.rgb(10, 20, 36));
        setContentView(root);
        label(root, "Открыть ID в Telegram", 24, Color.WHITE);
        label(root, "Код АБ Россия: " + id.substring(0, 6) + "…" + id.substring(id.length() - 4), 18, Color.LTGRAY);
        label(root, "Telegram или выбранный браузер получит этот ID для @PolarWallet_bot. Получатель и сумма пока не проверены. Открытие бота не создаёт платёж; перед оплатой сверьте реквизиты с заказом.",
                17, Color.LTGRAY);
        Button open = new Button(this);
        open.setText("Открыть Telegram");
        open.setAllCaps(false);
        open.setOnClickListener(clicked -> {
            try { startActivity(Handoff.intent(this, id)); }
            catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_LONG).show();
            }
            finish();
        });
        root.addView(open);
        Button cancel = new Button(this);
        cancel.setText("Отмена");
        cancel.setAllCaps(false);
        cancel.setOnClickListener(clicked -> finish());
        root.addView(cancel);
    }

    private void label(LinearLayout root, String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 25;
        root.addView(view, params);
    }
}
