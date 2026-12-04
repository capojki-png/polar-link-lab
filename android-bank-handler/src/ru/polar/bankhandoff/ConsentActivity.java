package ru.polar.bankhandoff;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Explicit review before sharing an unverified QR candidate with another app. */
public final class ConsentActivity extends Activity {
    static final String EXTRA_ID = "ru.polar.bankhandoff.consent.ID";

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String id = getIntent().getStringExtra(EXTRA_ID);
        final String candidate;
        try { candidate = BankUrl.candidateQrUrl(id); }
        catch (IllegalArgumentException ignored) { finish(); return; }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 40, 28, 28);
        root.setBackgroundColor(Color.rgb(10, 20, 36));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
        label(root, "Проверить QR-кандидат", 24, Color.WHITE);
        label(root, "ID из ссылки АБ Россия: " + id, 17, Color.LTGRAY);
        label(root, "Возможная ссылка для отправки: " + candidate, 17, Color.WHITE);
        label(root, "Мы не подтвердили, что эта ссылка НСПК относится к вашему заказу. Выберите Telegram → @PolarWallet_bot, проверьте текст и нажмите «Отправить» сами. Затем сравните получателя, сумму и заказ в POLAR. При несовпадении отмените оплату.", 17, Color.LTGRAY);
        Button share = new Button(this);
        share.setText("Выбрать чат и отправить самому");
        share.setAllCaps(false);
        share.setOnClickListener(clicked -> {
            try { startActivity(Handoff.shareIntent(id)); }
            catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(this, "Приложение для отправки не найдено", Toast.LENGTH_LONG).show();
            }
        });
        root.addView(share);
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
