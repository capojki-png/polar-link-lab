package ru.polar.linklab;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final String PREFS = "lab_endpoint";
    private static final String HOST = "host";
    private static final String PORT = "port";
    private static final int PANEL = Color.rgb(11, 19, 34);
    private static final int TEXT = Color.rgb(244, 249, 253);
    private static final int MUTED = Color.rgb(181, 198, 219);
    private static final int ACCENT = Color.rgb(129, 222, 243);
    private static final int ERROR = Color.rgb(255, 175, 164);

    private LinearLayout content;
    private SharedPreferences preferences;
    private EditText hostInput;
    private EditText portInput;
    private TextView endpointStatus;
    private TextView launchStatus;
    private CheckBox setupReady;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        getWindow().setStatusBarColor(PANEL);
        getWindow().setNavigationBarColor(PANEL);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PANEL);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(20), dp(20), dp(24));
        content.setFocusableInTouchMode(true);
        scroll.addView(content);
        setContentView(scroll);

        body(R.string.lab_status, 17, ACCENT, 8).setTypeface(null, Typeface.BOLD);
        body(R.string.app_name, 30, TEXT, 5).setTypeface(null, Typeface.BOLD);
        body(R.string.intro, 16, MUTED, 22);

        section(R.string.endpoint_heading);
        hostInput = input(R.string.host_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI, 253);
        portInput = input(R.string.port_hint, InputType.TYPE_CLASS_NUMBER, 5);
        String savedHost = preferences.getString(HOST, "");
        int savedPort = preferences.getInt(PORT, 0);
        hostInput.setText(savedHost);
        if (savedPort > 0) {
            portInput.setText(Integer.toString(savedPort));
        }
        button(R.string.save_endpoint, () -> validatedEndpoint(true));
        endpointStatus = body(R.string.endpoint_required, 15, MUTED, 20);
        endpointStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if (!savedHost.isEmpty() && savedPort > 0) {
            endpointStatus.setText(getString(R.string.endpoint_saved, savedHost, savedPort));
        }

        section(R.string.setup_heading);
        body(R.string.setup_proxy, 16, TEXT, 4);
        button(R.string.wifi_settings, () -> openSettings(Settings.ACTION_WIFI_SETTINGS));
        body(R.string.setup_ca, 16, TEXT, 4);
        button(R.string.certificate_settings, () -> openSettings(Settings.ACTION_SECURITY_SETTINGS));
        body(R.string.ca_unknown, 15, ACCENT, 8);
        body(R.string.setup_auth, 15, MUTED, 10);

        setupReady = new CheckBox(this);
        setupReady.setText(R.string.confirm_setup);
        setupReady.setTextColor(TEXT);
        setupReady.setTextSize(15);
        add(setupReady, 4);
        button(R.string.open_checkout, this::openCheckout);
        launchStatus = body(0, 15, ERROR, 8);
        launchStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body(R.string.cleanup, 15, MUTED, 0);
        watchEndpointEdits();
        content.requestFocus();
    }

    private void watchEndpointEdits() {
        TextWatcher listener = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                setupReady.setChecked(false);
                launchStatus.setText("");
                endpointStatus.setText(R.string.endpoint_required);
                endpointStatus.setTextColor(MUTED);
            }

            @Override
            public void afterTextChanged(Editable text) {}
        };
        hostInput.addTextChangedListener(listener);
        portInput.addTextChangedListener(listener);
    }

    private LabCheckout validatedEndpoint(boolean save) {
        String host = hostInput.getText().toString();
        String port = portInput.getText().toString();
        LabCheckout endpoint;
        try {
            endpoint = LabCheckout.parse(host, port);
        } catch (IllegalArgumentException ignored) {
            int message = host.trim().isEmpty() || port.trim().isEmpty()
                ? R.string.endpoint_required : R.string.endpoint_invalid;
            endpointStatus.setText(message);
            endpointStatus.setTextColor(ERROR);
            launchStatus.setText(message);
            return null;
        }
        if (save) {
            preferences.edit().putString(HOST, endpoint.host).putInt(PORT, endpoint.port).apply();
            endpointStatus.setText(getString(R.string.endpoint_saved, endpoint.host, endpoint.port));
            endpointStatus.setTextColor(MUTED);
            launchStatus.setText("");
        }
        return endpoint;
    }

    private void openCheckout() {
        LabCheckout endpoint = validatedEndpoint(false);
        if (endpoint == null) {
            return;
        }
        if (!setupReady.isChecked()) {
            launchStatus.setText(R.string.setup_required);
            return;
        }
        launchStatus.setText("");
        Intent launch = new Intent(Intent.ACTION_VIEW, Uri.parse(endpoint.checkoutUrl()));
        launch.setPackage("com.android.chrome");
        try {
            startActivity(launch);
        } catch (ActivityNotFoundException | SecurityException ignored) {
            launchStatus.setText(R.string.chrome_missing);
        }
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (ActivityNotFoundException | SecurityException ignored) {
            launchStatus.setText(R.string.settings_missing);
            launchStatus.announceForAccessibility(getString(R.string.settings_missing));
        }
    }

    private void section(int text) {
        body(text, 19, TEXT, 7).setTypeface(null, Typeface.BOLD);
    }

    private TextView body(int text, int size, int color, int bottom) {
        TextView view = new TextView(this);
        if (text != 0) {
            view.setText(text);
        }
        view.setTextSize(size);
        view.setTextColor(color);
        add(view, bottom);
        return view;
    }

    private EditText input(int hint, int inputType, int maxLength) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setTextColor(TEXT);
        view.setHintTextColor(MUTED);
        view.setInputType(inputType);
        view.setSingleLine(true);
        view.setTextSize(17);
        view.setFilters(new InputFilter[] { new InputFilter.LengthFilter(maxLength) });
        add(view, 8);
        return view;
    }

    private void button(int label, Runnable onClick) {
        Button view = new Button(this);
        view.setText(label);
        view.setAllCaps(false);
        view.setTextColor(TEXT);
        view.setOnClickListener(clicked -> onClick.run());
        add(view, 7);
    }

    private void add(View view, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(bottom);
        content.addView(view, params);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
