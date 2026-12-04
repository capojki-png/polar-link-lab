package ru.polar.bankhandoff;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** An explicit user gesture is required for manual review and unverified Chrome builds. */
public final class ChromeConfirmActivity extends Activity {
    static final String EXTRA_ID = "ru.polar.bankhandoff.chrome.ID";
    static final String EXTRA_MANUAL_AD = "ru.polar.bankhandoff.chrome.MANUAL_AD";

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String rawId = getIntent().getStringExtra(EXTRA_ID);
        String id = BankUrl.identifier("https://abrdirect.ru/c2b/qr/" + rawId);
        if (id == null || !id.equals(rawId)) { finish(); return; }
        boolean bd = BankUrl.route(id) == BankUrl.Route.TELEGRAM_QR_DRAFT;
        boolean manualAd = getIntent().getBooleanExtra(EXTRA_MANUAL_AD, false);
        if (manualAd && bd) { finish(); return; }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 40, 28, 28);
        root.setBackgroundColor(Color.rgb(10, 20, 36));
        setContentView(root);
        label(root, manualAd ? "Вы ввели ссылку АБ Россия в Chrome"
                : "Chrome открыл ссылку АБ Россия", 24, Color.WHITE);
        label(root, manualAd
                ? "POLAR увидел точный адрес с ID, отличным от BD, в строке Chrome. Переход не произойдёт без вашего подтверждения. Если это приватная вкладка, вернитесь в Chrome."
                : "Эта версия Chrome не проверена для автоперехода. Приложение не может надёжно исключить приватную вкладку; ссылка останется в Chrome, пока вы не подтвердите переход.",
                17, Color.LTGRAY);
        label(root, "ID: " + id.substring(0, 6) + "…" + id.substring(id.length() - 4), 17, Color.LTGRAY);
        label(root, manualAd
                ? "Откроется только локальный просмотр ID. Получатель и сумма не проверены; ссылка НСПК и платёж не создаются."
                : bd
                ? "Любой сайт мог перенаправить браузер на этот адрес. При открытии t.me платёжный BD-код увидит Telegram или выбранный браузер. QR-ссылка появится как черновик: не меняйте её и нажмите «Отправить» сами. Если бот предложит оплату, сравните получателя и сумму с заказом и подтвердите платёж отдельно."
                : "Любой сайт мог перенаправить браузер на этот адрес. ID не является BD QR-кодом: откроется только локальный просмотр. Ссылка НСПК и платёж не создаются.",
                17, Color.LTGRAY);
        Button open = new Button(this);
        open.setText(bd ? "Открыть черновик в Telegram" : "Просмотреть ID");
        open.setAllCaps(false);
        open.setOnClickListener(clicked -> {
            if (!handoffStillAuthorized()) { finish(); return; }
            try { startActivity(Handoff.intent(this, id)); }
            catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(this, "Приложение для открытия ссылки не найдено", Toast.LENGTH_LONG).show();
            }
            finish();
        });
        root.addView(open);
        Button cancel = new Button(this);
        cancel.setText("Вернуться в Chrome");
        cancel.setAllCaps(false);
        cancel.setOnClickListener(clicked -> returnToChrome());
        root.addView(cancel);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!handoffStillAuthorized()) finish();
    }

    private boolean handoffStillAuthorized() {
        if (!getSharedPreferences(ChromeLinkService.PREFERENCES, MODE_PRIVATE)
                .getBoolean(ChromeLinkService.ENABLED, false)) return false;
        AccessibilityManager manager = (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        if (manager == null) return false;
        ComponentName service = new ComponentName(this, ChromeLinkService.class);
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (service.equals(ComponentName.unflattenFromString(info.getId()))) return true;
        }
        return false;
    }

    @Override public void onBackPressed() { returnToChrome(); }

    private void returnToChrome() {
        Intent chrome = getPackageManager().getLaunchIntentForPackage("com.android.chrome");
        if (chrome != null) {
            chrome.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            try { startActivity(chrome); } catch (RuntimeException ignored) { /* Close this screen. */ }
        }
        finish();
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
