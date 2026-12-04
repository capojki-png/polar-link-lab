package ru.polar.bankhandoff;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A local, read-only endpoint for ABR identifiers that are not BD QR tokens. */
public final class ReviewActivity extends Activity {
    static final String EXTRA_ID = "ru.polar.bankhandoff.review.ID";

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String id = getIntent().getStringExtra(EXTRA_ID);
        try {
            if (BankUrl.route(id) != BankUrl.Route.READ_ONLY_REVIEW) { finish(); return; }
        } catch (IllegalArgumentException ignored) { finish(); return; }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 40, 28, 28);
        root.setBackgroundColor(Color.rgb(10, 20, 36));
        setContentView(root);
        label(root, "POLAR · просмотр ссылки", 24, Color.WHITE);
        label(root, "АБ Россия передал ID:", 17, Color.LTGRAY);
        label(root, id, 17, Color.WHITE);
        label(root, "Это не BD QR-код. POLAR не преобразует такой ID в ссылку НСПК и не начинает оплату. Получателя и сумму здесь проверить нельзя. Вернитесь к исходному заказу и банку.", 17, Color.LTGRAY);
        Button close = new Button(this);
        close.setText("Вернуться");
        close.setAllCaps(false);
        close.setOnClickListener(clicked -> finish());
        root.addView(close);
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
