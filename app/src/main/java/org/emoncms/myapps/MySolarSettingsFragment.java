package org.emoncms.myapps;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.MultiSelectListPreference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;

import com.android.volley.toolbox.JsonArrayRequest;

import org.json.JSONException;
import org.json.JSONObject;

public class MySolarSettingsFragment extends PreferenceFragmentCompat
        implements SharedPreferences.OnSharedPreferenceChangeListener {
    static final String TAG = "MSSETTINGSFRAGMENT";

    private String emoncmsProtocol;
    private String emoncmsURL;
    private String emoncmsAPIKEY;
    MultiSelectListPreference powerFeedPreference;
    final Handler mHandler = new Handler(Looper.getMainLooper());
    SharedPreferences sp;

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        // Load the preferences from an XML resource
        setPreferencesFromResource(R.xml.ms_preferences, rootKey);

        sp = PreferenceManager.getDefaultSharedPreferences(requireContext());
        loadValues();
        powerFeedPreference = findPreference("mysolar_power_feeds");
        updateFeedList();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ActionBar actionBar = ((AppCompatActivity) requireActivity()).getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.ms_settings_title);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Set up a listener whenever a key changes
        SharedPreferences prefs = getPreferenceScreen().getSharedPreferences();
        if (prefs != null) {
            prefs.registerOnSharedPreferenceChangeListener(this);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // Set up a listener whenever a key changes
        SharedPreferences prefs = getPreferenceScreen().getSharedPreferences();
        if (prefs != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(this);
        }
        if (getContext() != null) {
            HTTPClient.getInstance(getContext()).cancellAll(TAG);
        }
        mHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, @Nullable String key) {
        if ("emoncms_url".equals(key) || "emoncms_apikey".equals(key) || "emoncms_usessl".equals(key)) {
            loadValues();
            updateFeedList();
        }
    }

    void loadValues() {
        emoncmsProtocol = sp.getBoolean("emoncms_usessl", false) ? "https://" : "http://";
        emoncmsURL = sp.getString("emoncms_url", "");
        emoncmsAPIKEY = sp.getString("emoncms_apikey", "");
    }

    private void updateFeedList() {
        if (!emoncmsURL.isEmpty() && !emoncmsAPIKEY.isEmpty()) {
            mHandler.post(mRunnable);
        }
    }

    private final Runnable mRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) {
                return;
            }
            String url = String.format("%s%s/feed/list.json?apikey=%s", emoncmsProtocol, emoncmsURL, emoncmsAPIKEY);

            JsonArrayRequest jsArrayRequest = new JsonArrayRequest(
                    url,
                    response -> {
                        if (!isAdded() || powerFeedPreference == null) {
                            return;
                        }
                        CharSequence[] entries = new String[response.length()];
                        CharSequence[] entryValues = new String[response.length()];
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject row;
                            try {
                                row = response.getJSONObject(i);

                                String id = row.getString("id");
                                String name = row.getString("name");
                                entries[i] = name;
                                entryValues[i] = id;
                            } catch (JSONException e) {
                                e.printStackTrace();
                            }
                        }
                        if (entries.length > 0 && entryValues.length > 0) {
                            powerFeedPreference.setEntries(entries);
                            powerFeedPreference.setEntryValues(entryValues);
                            powerFeedPreference.setEnabled(true);
                        }
                    },
                    error -> {
                        if (!isAdded()) {
                            return;
                        }
                        if (powerFeedPreference != null) {
                            powerFeedPreference.setEnabled(false);
                        }

                        new AlertDialog.Builder(requireContext())
                                .setTitle(R.string.error)
                                .setMessage(R.string.feed_download_error_message)
                                .setPositiveButton(android.R.string.ok, null)
                                .setIcon(android.R.drawable.ic_dialog_alert)
                                .show();
                    });
            jsArrayRequest.setTag(TAG);
            HTTPClient.getInstance(requireContext()).addToRequestQueue(jsArrayRequest);
        }
    };
}