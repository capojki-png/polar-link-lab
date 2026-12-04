package ru.polar.bankhandoff;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.verify.domain.DomainVerificationManager;
import android.content.pm.verify.domain.DomainVerificationUserState;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityManager;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private TextView autoStatus;
    private TextView systemStatus;
    private TextView linkStatus;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 32, 24, 24);
        root.setBackgroundColor(Color.rgb(10, 20, 36));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
        label(root, "POLAR Link", 26, Color.WHITE);
        label(root, "Тестовый просмотр ссылки АБ Россия", 19, Color.rgb(255, 195, 86));
        label(root, "Приложение распознаёт точный адрес abrdirect.ru/c2b/qr/ и 32-символьный ID из заглавных букв и цифр. BD открывает черновик QR-ссылки для @PolarWallet_bot; любой другой ID открывается только на локальном экране просмотра без оплаты. Включите обработку ссылок abrdirect.ru в Android 12+. VPN и сертификат не нужны.", 17, Color.LTGRAY);
        label(root, "Для BD платёжный код увидят Telegram и выбранный обработчик t.me. Сообщение не отправляется автоматически: нажмите «Отправить» сами. Не меняйте подготовленную QR-ссылку; если бот предложит оплату, сравните получателя и сумму с заказом и подтвердите платёж отдельно. Для других ID ссылка НСПК не создаётся. Реальная оплата через эту сборку не проверена.", 15, Color.LTGRAY);
        label(root, "Если сайт сам перенаправил вас в Chrome и открылся банк, выберите «Поделиться» → «Просмотр ссылки в POLAR», затем подтвердите открытие. Приложение принимает только полную ссылку АБ Россия.", 15, Color.LTGRAY);
        label(root, "Распознавание ссылок в Chrome — отдельная опция. Android выдаёт службе широкое разрешение на просмотр экрана устройства. Служба читает строку адреса Chrome, признак инкогнито и индикатор защищённого соединения. События других приложений используются только для очистки временного состояния; их содержимое не читается. Любой сайт может перенаправить Chrome на точный адрес https://abrdirect.ru/c2b/qr/<ID>. На проверенной сборке Chrome 124.0.6367.219 соответствующий экран откроется автоматически; для BD отправка сообщения остаётся вашим действием. На других версиях при доступных элементах Chrome сначала появится отдельное подтверждение, иначе используйте «Поделиться». Если Chrome изменил признак инкогнито, возможна приватная вкладка — вы решаете, передавать ли ID дальше. Другие адреса временно сравниваются в памяти, но не сохраняются в хранилище и не отправляются.", 15, Color.LTGRAY);
        autoStatus = new TextView(this);
        autoStatus.setTextColor(Color.WHITE);
        autoStatus.setTextSize(15);
        root.addView(autoStatus);
        systemStatus = new TextView(this);
        systemStatus.setTextColor(Color.WHITE);
        systemStatus.setTextSize(15);
        root.addView(systemStatus);
        linkStatus = new TextView(this);
        linkStatus.setTextColor(Color.WHITE);
        linkStatus.setTextSize(15);
        root.addView(linkStatus);
        refreshStatus();
        button(root, "Разрешить распознавание в Chrome", () -> {
            getSharedPreferences(ChromeLinkService.PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(ChromeLinkService.ENABLED, true).apply();
            refreshStatus();
            openAccessibilitySettings();
        });
        button(root, "Выключить распознавание в Chrome", () -> {
            getSharedPreferences(ChromeLinkService.PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(ChromeLinkService.ENABLED, false).apply();
            refreshStatus();
        });
        label(root, "Для полного выключения: выключите распознавание кнопкой выше, откройте настройки службы Android и отзовите доступ «POLAR Link · Chrome», затем в настройках ссылок выключите «Открывать поддерживаемые ссылки» для abrdirect.ru. Это два независимых способа перехода.", 15, Color.LTGRAY);
        button(root, "Настройки службы Android", this::openAccessibilitySettings);
        button(root, "Включить или отключить переход", () -> {
            Intent settings = new Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            try { startActivity(settings); }
            catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(this, "Откройте настройки приложения → Открывать по умолчанию", Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        if (autoStatus != null) refreshStatus();
    }

    private void refreshStatus() {
        boolean localEnabled = getSharedPreferences(ChromeLinkService.PREFERENCES, MODE_PRIVATE)
                .getBoolean(ChromeLinkService.ENABLED, false);
        autoStatus.setText(localEnabled ? "Распознавание Chrome: разрешено" : "Распознавание Chrome: выключено");
        AccessibilityManager manager = (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        ComponentName service = new ComponentName(this, ChromeLinkService.class);
        boolean systemEnabled = false;
        if (manager != null) {
            for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(
                    AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
                if (service.equals(ComponentName.unflattenFromString(info.getId()))) {
                    systemEnabled = true;
                    break;
                }
            }
        }
        systemStatus.setText(systemEnabled ? "Служба Android: включена" : "Служба Android: выключена");
        linkStatus.setText(appLinksEnabled() ? "Ссылки abrdirect.ru: включены" : "Ссылки abrdirect.ru: выключены или не подтверждены");
    }

    private boolean appLinksEnabled() {
        DomainVerificationManager manager = getSystemService(DomainVerificationManager.class);
        if (manager == null) return false;
        try {
            DomainVerificationUserState state = manager.getDomainVerificationUserState(getPackageName());
            if (state == null || !state.isLinkHandlingAllowed()) return false;
            Integer host = state.getHostToStateMap().get("abrdirect.ru");
            return host != null && (host == DomainVerificationUserState.DOMAIN_STATE_SELECTED
                    || host == DomainVerificationUserState.DOMAIN_STATE_VERIFIED);
        } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
            return false;
        }
    }

    private void openAccessibilitySettings() {
        try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        catch (ActivityNotFoundException | SecurityException ignored) {
            Toast.makeText(this, "Откройте настройки Android → Специальные возможности", Toast.LENGTH_LONG).show();
        }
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

    private void button(LinearLayout root, String value, Runnable action) {
        Button view = new Button(this);
        view.setText(value);
        view.setAllCaps(false);
        view.setOnClickListener(clicked -> action.run());
        root.addView(view);
    }
}
