package org.emoncms.myapps.settings;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import org.emoncms.myapps.BaseActivity;
import org.emoncms.myapps.BuildConfig;
import org.emoncms.myapps.R;

/**
 * Preferences which apply to the whole application
 */
public class AppSettingsFragment extends PreferenceFragmentCompat
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.main_preferences, rootKey);

        Preference mypref = findPreference("appinfo");
        if (mypref != null) {
            mypref.setTitle(getString(R.string.settings_title_app_information) + " " + BuildConfig.VERSION_NAME);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
        if (prefs != null) {
            prefs.registerOnSharedPreferenceChangeListener(this);
        }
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
        if (getString(R.string.setting_language).equals(key) && isAdded()) {
            BaseActivity.applyLanguagePreference(requireContext());
        }
    }
}