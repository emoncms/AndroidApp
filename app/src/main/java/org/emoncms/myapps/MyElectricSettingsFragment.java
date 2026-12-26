package org.emoncms.myapps;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.os.BundleCompat;
import androidx.fragment.app.Fragment;

import com.android.volley.toolbox.JsonArrayRequest;

import org.emoncms.myapps.db.EmonDatabaseHelper;
import org.emoncms.myapps.myelectric.MyElectricSettings;
import org.emoncms.myapps.settings.FeedSpinnerAdapter;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment for setting the feed settings for the account
 */
public class MyElectricSettingsFragment extends Fragment {
    static final String TAG = "MESETTINGSFRAGMENT";

    private String emoncmsProtocol;
    private String emoncmsURL;
    private String emoncmsAPIKEY;
    Spinner powerFeedPreference;
    Spinner kWhFeedPreference;
    EditText namePreference;
    Spinner currencyPreference;
    Spinner scalePreference;
    EditText unitCostPreference;
    EditText customCurrencyPreference;
    final Handler mHandler = new Handler(Looper.getMainLooper());
    SharedPreferences sp;

    private String[] powerValueArray;
    private String[] costSymbolArray;

    private MyElectricSettings settings;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle args = getArguments();
        if (args != null) {
            settings = BundleCompat.getParcelable(args, "settings", MyElectricSettings.class);
        }
        sp = EmonApplication.get().getSharedPreferences(EmonApplication.get().getCurrentAccount());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {
        View result = inflater.inflate(R.layout.page_settings, container, false);
        powerFeedPreference = result.findViewById(R.id.powerFeedSpinner);
        kWhFeedPreference = result.findViewById(R.id.useFeedSpinner);
        scalePreference = result.findViewById(R.id.escaleSpinner);

        ArrayAdapter<CharSequence> scaleArray = ArrayAdapter.createFromResource(
                result.getContext(),
                R.array.escale_text,
                androidx.appcompat.R.layout.support_simple_spinner_dropdown_item);
        scalePreference.setAdapter(scaleArray);
        scalePreference.setSelection(scaleValueToIndex(settings.getPowerScale()));

        namePreference = result.findViewById(R.id.page_name);
        currencyPreference = result.findViewById(R.id.currency);
        unitCostPreference = result.findViewById(R.id.costUnit);
        customCurrencyPreference = result.findViewById(R.id.customCurrency);

        ArrayAdapter<CharSequence> costUnitArray = ArrayAdapter.createFromResource(
                result.getContext(),
                R.array.me_cost_text,
                androidx.appcompat.R.layout.support_simple_spinner_dropdown_item);
        currencyPreference.setAdapter(costUnitArray);
        currencyPreference.setSelection(costSymbolToIndex(settings.getCostSymbol()));

        unitCostPreference.setText(String.valueOf(settings.getUnitCost()));
        customCurrencyPreference.setText(settings.getCustomCurrencySymbol());
        namePreference.setText(settings.getName());
        return result;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ActionBar actionBar = ((AppCompatActivity) requireActivity()).getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.me_settings_title);
        }

        costSymbolArray = getResources().getStringArray(R.array.me_cost_values);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadValues();
        updateFeedList();
    }

    private int scaleValueToIndex(String symbol) {
        if (powerValueArray == null) {
            powerValueArray = getResources().getStringArray(R.array.escale_values);
        }

        for (int i = 0; i < powerValueArray.length; i++) {
            if (powerValueArray[i].equals(symbol)) {
                return i;
            }
        }
        return 0;
    }

    private int costSymbolToIndex(String symbol) {
        if (costSymbolArray == null) {
            costSymbolArray = getResources().getStringArray(R.array.me_cost_values);
        }

        for (int i = 0; i < costSymbolArray.length; i++) {
            if (costSymbolArray[i].equals(symbol)) {
                return i;
            }
        }
        return 0;
    }

    @Override
    public void onPause() {
        savePage();

        super.onPause();
        if (getContext() != null) {
            HTTPClient.getInstance(getContext()).cancellAll(TAG);
        }
        mHandler.removeCallbacksAndMessages(null);
    }

    private void savePage() {
        if (settings != null && !settings.isDeleted() && isAdded()) {
            Log.d("emon-settings", "Saving Page");

            if (powerFeedPreference.getAdapter() != null) {
                settings.setPowerFeedId((int) powerFeedPreference.getSelectedItemId());
            }
            if (kWhFeedPreference.getAdapter() != null) {
                settings.setUseFeedId((int) kWhFeedPreference.getSelectedItemId());
            }
            settings.setName(namePreference.getText().toString());
            settings.setUnitCost(unitCostPreference.getText().toString());

            String[] scaleArray = getResources().getStringArray(R.array.escale_values);
            String scaleValue = scaleArray[scalePreference.getSelectedItemPosition()];
            settings.setPowerScale(scaleValue);

            String[] symbolArray = getResources().getStringArray(R.array.me_cost_values);
            String currencySymbol = symbolArray[currencyPreference.getSelectedItemPosition()];

            settings.setCostSymbol(currencySymbol);
            settings.setCustomCurrencySymbol(customCurrencyPreference.getText().toString());

            Log.w("settings", "Setting Cost Symbol to " + currencySymbol);

            if (settings.getId() == 0) {
                Log.d("settings", "Inserting");
                int id = EmonDatabaseHelper.getInstance(requireContext()).addPage(EmonApplication.get().getCurrentAccount(), settings);
                settings.setId(id);
                EmonApplication.get().addPage(settings);
            } else {
                Log.d("settings", "Updating");
                EmonDatabaseHelper.getInstance(requireContext()).updatePage(settings.getId(), settings);
                EmonApplication.get().updatePage(settings);
            }
        }
    }

    void loadValues() {
        emoncmsProtocol = sp.getBoolean("emoncms_usessl", false) ? "https://" : "http://";
        emoncmsURL = sp.getString("emoncms_url", "");
        emoncmsAPIKEY = sp.getString("emoncms_apikey", "");

        Log.d("PREF URL", emoncmsURL);
    }

    private void updateFeedList() {
        if (!emoncmsURL.isEmpty() && !emoncmsAPIKEY.isEmpty()) {
            mHandler.post(runnableFeedLoader);
        }
    }

    private final Runnable runnableFeedLoader = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) {
                return;
            }
            String url = String.format("%s%s/feed/list.json?apikey=%s", emoncmsProtocol, emoncmsURL, emoncmsAPIKEY);

            JsonArrayRequest jsArrayRequest = new JsonArrayRequest(
                    url,
                    response -> {
                        if (!isAdded() || getContext() == null) {
                            return;
                        }
                        List<String> powerEntryList = new ArrayList<>();
                        List<Integer> powerEntryValueList = new ArrayList<>();

                        powerEntryList.add("AUTO");
                        powerEntryValueList.add(-1);

                        List<String> kwhFeedEntryList = new ArrayList<>();
                        List<Integer> kwhFeedEntryValueList = new ArrayList<>();

                        kwhFeedEntryList.add("AUTO");
                        kwhFeedEntryValueList.add(-1);

                        for (int i = 0; i < response.length(); i++) {
                            JSONObject row;
                            try {
                                row = response.getJSONObject(i);

                                int id = row.getInt("id");
                                String name = row.getString("name");
                                int engineType = row.getInt("engine");

                                if (engineType == 2 ||
                                        engineType == 5 ||
                                        engineType == 6) {
                                    powerEntryList.add(name);
                                    powerEntryValueList.add(id);
                                    kwhFeedEntryList.add(name);
                                    kwhFeedEntryValueList.add(id);
                                }
                            } catch (JSONException e) {
                                e.printStackTrace();
                            }
                        }

                        FeedSpinnerAdapter powerSpinnerAdapter = new FeedSpinnerAdapter(
                                requireContext(),
                                androidx.appcompat.R.layout.support_simple_spinner_dropdown_item,
                                powerEntryValueList,
                                powerEntryList);
                        powerFeedPreference.setAdapter(powerSpinnerAdapter);
                        powerFeedPreference.setEnabled(true);
                        powerFeedPreference.setSelection(Math.max(0, powerEntryValueList.indexOf(settings.getPowerFeedId())));

                        FeedSpinnerAdapter useSpinnerAdapter = new FeedSpinnerAdapter(
                                requireContext(),
                                androidx.appcompat.R.layout.support_simple_spinner_dropdown_item,
                                kwhFeedEntryValueList,
                                kwhFeedEntryList);
                        kWhFeedPreference.setAdapter(useSpinnerAdapter);
                        kWhFeedPreference.setEnabled(true);
                        kWhFeedPreference.setSelection(Math.max(0, kwhFeedEntryValueList.indexOf(settings.getUseFeedId())));
                    },
                    error -> {
                        if (!isAdded() || getContext() == null) {
                            return;
                        }
                        powerFeedPreference.setEnabled(false);
                        kWhFeedPreference.setEnabled(false);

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