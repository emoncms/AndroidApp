package org.emoncms.myapps.settings;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.google.android.material.snackbar.Snackbar;

import org.emoncms.myapps.EmonApplication;
import org.emoncms.myapps.R;
import org.emoncms.myapps.barcodescanner.BarcodeCaptureActivity;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AccountSettingsFragment extends PreferenceFragmentCompat
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final Pattern QR_CODE_PATTERN =
            Pattern.compile("^(http[s]?)://([^:/\\s]+.*)/app\\?[readkey=]+=([^&]+)#myelectric");

    private String account;

    private final ActivityResultLauncher<Intent> barcodeLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    String rawValue = result.getData().getStringExtra(BarcodeCaptureActivity.EXTRA_BARCODE_VALUE);
                    handleScannedQrCode(rawValue);
                }
            });

    public static class QrCodeConfig {
        public final boolean useSsl;
        public final String url;
        public final String apiKey;

        public QrCodeConfig(boolean useSsl, String url, String apiKey) {
            this.useSsl = useSsl;
            this.url = url;
            this.apiKey = apiKey;
        }
    }

    @Nullable
    public static QrCodeConfig parseQrCode(@Nullable String rawValue) {
        if (rawValue == null) {
            return null;
        }
        Matcher matcher = QR_CODE_PATTERN.matcher(rawValue.trim());
        if (matcher.matches() && matcher.groupCount() == 3) {
            boolean useSsl = "https".equalsIgnoreCase(matcher.group(1));
            return new QrCodeConfig(useSsl, matcher.group(2), matcher.group(3));
        }
        return null;
    }

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        Bundle args = getArguments();
        account = args != null ? args.getString("account") : null;
        Log.d("prefs", "created " + account);

        if (account != null) {
            getPreferenceManager().setSharedPreferencesName(EmonApplication.getAccountSettingsFile(account));
        }

        // Load the preferences from an XML resource
        setPreferencesFromResource(R.xml.account_preferences, rootKey);
        bindQrCodePreference();
    }

    private void bindQrCodePreference() {
        Preference button = findPreference("scanqrcode");
        if (button != null) {
            button.setOnPreferenceClickListener(preference -> {
                Intent intent = new Intent(requireContext(), BarcodeCaptureActivity.class);
                barcodeLauncher.launch(intent);
                return true;
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d("prefs", String.valueOf(getPreferenceManager().getSharedPreferencesName()));

        SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
        if (prefs != null) {
            prefs.registerOnSharedPreferenceChangeListener(this);
        }
        bindQrCodePreference();
    }

    @Override
    public void onPause() {
        SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
        if (prefs != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(this);
        }
        super.onPause();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, @Nullable String key) {
        Log.d("settings", "prefs changed: " + key);
        if ("emoncms_name".equals(key) && account != null) {
            Log.d("settings", "name was changed");
            EmonApplication.get().updateAccount(account, sharedPreferences.getString(key, "Name Not Set"));
        }
    }

    private void handleScannedQrCode(@Nullable String rawValue) {
        QrCodeConfig config = parseQrCode(rawValue);
        View view = getView();

        if (config != null && account != null) {
            SharedPreferences sp = EmonApplication.get().getSharedPreferences(account);
            sp.edit()
                    .putString(getString(R.string.setting_url), config.url)
                    .putString(getString(R.string.setting_apikey), config.apiKey)
                    .putBoolean(getString(R.string.setting_usessl), config.useSsl)
                    .apply();

            setPreferenceScreen(null);
            setPreferencesFromResource(R.xml.account_preferences, null);
            bindQrCodePreference();

            showSnackbar(view, R.string.qr_code_success);
        } else {
            showSnackbar(view, R.string.qr_code_fail);
        }
    }

    private void showSnackbar(@Nullable View view, int messageResId) {
        if (view == null) {
            return;
        }
        Snackbar sn = Snackbar.make(view, messageResId, Snackbar.LENGTH_LONG);
        sn.getView().setBackgroundColor(Color.GRAY);
        TextView tv = sn.getView().findViewById(com.google.android.material.R.id.snackbar_text);
        if (tv != null) {
            tv.setTypeface(null, Typeface.BOLD);
        }
        sn.show();
    }
}