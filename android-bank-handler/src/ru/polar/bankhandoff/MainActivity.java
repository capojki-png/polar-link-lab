package ru.polar.bankhandoff;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 32, 24, 24);
        root.setBackgroundColor(Color.rgb(10, 20, 36));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
        label(root, "POLAR Link", 26, Color.WHITE);
        label(root, "Оплата через POLAR", 19, Color.rgb(255, 195, 86));
        label(root, "При выборе АБ Россия на странице оплаты Android может открыть POLAR. Включите обработку ссылок для abrdirect.ru в системных настройках. VPN и сертификат не нужны. Требуется Android 12 или новее.", 17, Color.LTGRAY);
        label(root, "В Telegram передаётся только BD-код из ссылки АБ Россия. Сумма из адреса игнорируется: перед оплатой POLAR покажет получателя и сумму, полученные при проверке кассой. Сверьте их с заказом и подтвердите оплату отдельно.", 15, Color.LTGRAY);
        label(root, "Если сайт сам перенаправил вас в Chrome и открылся банк, выберите «Поделиться» → «POLAR Link», затем подтвердите открытие. Это передаст полную ссылку без доступа к остальным страницам.", 15, Color.LTGRAY);
        label(root, "Автопереход из Chrome — отдельная опция. Android выдаёт службе широкое разрешение на просмотр экрана устройства. Реализация POLAR Link обрабатывает события только Chrome и читает в нём строку адреса и индикатор защищённого соединения. Только точный адрес https://abrdirect.ru/c2b/qr/BD… откроет POLAR. Данные страницы, другие адреса и история не сохраняются и не отправляются. Если Chrome не покажет знакомый индикатор защищённого соединения, переход останется в браузере.", 15, Color.LTGRAY);
        TextView autoStatus = new TextView(this);
        autoStatus.setTextColor(Color.WHITE);
        autoStatus.setTextSize(15);
        root.addView(autoStatus);
        Runnable updateAutoStatus = () -> autoStatus.setText(getSharedPreferences(ChromeLinkService.PREFERENCES, MODE_PRIVATE)
                .getBoolean(ChromeLinkService.ENABLED, false)
                ? "Автопереход разрешён в POLAR Link. Проверьте, что служба также включена в настройках Android."
                : "Автопереход выключен в POLAR Link.");
        updateAutoStatus.run();
        button(root, "Разрешить автопереход из Chrome", () -> {
            getSharedPreferences(ChromeLinkService.PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(ChromeLinkService.ENABLED, true).apply();
            updateAutoStatus.run();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });
        button(root, "Выключить автопереход из Chrome", () -> {
            getSharedPreferences(ChromeLinkService.PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(ChromeLinkService.ENABLED, false).apply();
            updateAutoStatus.run();
        });
        label(root, "Чтобы вернуть обычный переход в банк, откройте эти же настройки и выключите «Открывать поддерживаемые ссылки». Вы можете включить их снова в любой момент.", 15, Color.LTGRAY);
        button(root, "Включить или отключить переход", () -> {
            Intent settings = new Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            try { startActivity(settings); }
            catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(this, "Откройте настройки приложения → Открывать по умолчанию", Toast.LENGTH_LONG).show();
            }
        });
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
