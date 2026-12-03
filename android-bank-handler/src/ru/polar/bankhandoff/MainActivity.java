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
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 32, 24, 24);
        root.setBackgroundColor(Color.rgb(10, 20, 36));
        setContentView(root);
        label(root, "POLAR Link", 26, Color.WHITE);
        label(root, "Тест перехода · оплаты нет", 19, Color.rgb(255, 195, 86));
        label(root, "При выборе АБ Россия на странице оплаты Android может открыть POLAR. Включите обработку ссылок для abrdirect.ru в системных настройках. VPN и сертификат не нужны. Требуется Android 12 или новее.", 17, Color.LTGRAY);
        label(root, "В Telegram передаётся только AD- или BD-код из ссылки. Параметры суммы игнорируются. Публичный POLAR пока не поддерживает оплату по этому переходу; тестируйте только открытие Telegram.", 15, Color.LTGRAY);
        label(root, "Чтобы вернуть обычный переход в банк, откройте эти же настройки и выключите «Открывать поддерживаемые ссылки». Вы можете включить их снова в любой момент.", 15, Color.LTGRAY);
        button(root, "Включить или отключить переход", () -> {
            Intent settings = new Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            try { startActivity(settings); }
            catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(this, "Откройте настройки приложения → Открывать по умолчанию", Toast.LENGTH_LONG).show();
            }
        });
        button(root, "Проверить тестовую ссылку", () -> {
            Intent link = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://abrdirect.ru/c2b/qr/BD000000000000000000000000000009"));
            link.addCategory(Intent.CATEGORY_BROWSABLE);
            try { startActivity(link); }
            catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(this, "Не удалось открыть тестовую ссылку", Toast.LENGTH_LONG).show();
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
