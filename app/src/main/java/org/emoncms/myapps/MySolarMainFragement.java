package org.emoncms.myapps;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

import com.android.volley.toolbox.JsonArrayRequest;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

public class MySolarMainFragement extends Fragment {
    static final String TAG = "MySolarMainFragement";
    static String emoncmsURL;
    static String emoncmsAPIKEY;
    static String emoncmsProtocol;
    static String powerCostSymbol;
    static float powerCost = 0;
    static float powerScale;
    float dpWidth = 0;

    TextView txtPower;
    TextView txtUseToday;
    TextView txtDebug;
    boolean blnDebugOnShow = false;
    final Handler mHandler = new Handler(Looper.getMainLooper());
    Float totalPowerUsage = 0F;

    int wattFeedId = 0;
    int kWhFeelId = 0;
    long timezone = 0;

    float powerNow = 0;

    boolean blnShowCost = false;

    private final Runnable mGetFeedsRunner = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) {
                return;
            }
            String url = String.format("%s%s/feed/list.json?apikey=%s", emoncmsProtocol, emoncmsURL, emoncmsAPIKEY);
            Log.i("EMONCMS:URL", "mGetFeedsRunner:" + url);
            JsonArrayRequest jsArrayRequest = new JsonArrayRequest(
                    url,
                    response -> {
                        if (!isAdded()) {
                            return;
                        }
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject row;
                            try {
                                row = response.getJSONObject(i);
                                int id = row.getInt("id");
                                if (id == wattFeedId) {
                                    powerNow = Float.parseFloat(row.getString("value"));
                                    updateTextFields();
                                } else if (id == kWhFeelId) {
                                    totalPowerUsage = ((Double) row.getDouble("value")).floatValue() * powerScale;
                                }
                            } catch (JSONException e) {
                                e.printStackTrace();
                            }
                        }

                        if (blnDebugOnShow) {
                            blnDebugOnShow = false;
                            txtDebug.setVisibility(View.GONE);
                        }
                        mHandler.postDelayed(mGetFeedsRunner, 10000);
                    },
                    error -> {
                        if (!isAdded()) {
                            return;
                        }
                        blnDebugOnShow = true;
                        txtDebug.setVisibility(View.VISIBLE);
                        mHandler.postDelayed(mGetFeedsRunner, 5000);
                    });

            jsArrayRequest.setTag(TAG);
            HTTPClient.getInstance(requireContext()).addToRequestQueue(jsArrayRequest);
        }
    };

    private void updateTextFields() {
        if (blnShowCost) {
            txtPower.setText(String.format(Locale.getDefault(), "%s%.2f/h", powerCostSymbol, (powerNow * 0.001) * powerCost));
        } else {
            txtPower.setText(String.format(Locale.getDefault(), "%.0fW", powerNow));
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences SP = PreferenceManager.getDefaultSharedPreferences(requireContext());
        emoncmsURL = SP.getString("emoncms_url", "emoncms.org");
        emoncmsAPIKEY = SP.getString("emoncms_apikey", null);
        emoncmsProtocol = SP.getBoolean("emoncms_usessl", false) ? "https://" : "http://";

        wattFeedId = Integer.parseInt(SP.getString("myelectric_power_feed", "-1"));
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.ms_fragment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ActionBar actionBar = ((AppCompatActivity) requireActivity()).getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.ms_title);
        }

        txtPower = view.findViewById(R.id.txtMSPower);
        txtDebug = view.findViewById(R.id.txtDebug);

        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.ms_menu, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();
                if (id == R.id.action_settings) {
                    return true;
                } else if (id == R.id.full_screen) {
                    boolean fullScreen = ((MainActivity) requireActivity()).setFullScreen();
                    if (fullScreen) {
                        item.setIcon(R.drawable.ic_fullscreen_exit_white_24dp);
                    } else {
                        item.setIcon(R.drawable.ic_fullscreen_white_24dp);
                    }
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    @Override
    public void onResume() {
        super.onResume();

        timezone = (long) Math.floor((Calendar.getInstance().get(Calendar.ZONE_OFFSET) + Calendar.getInstance().get(Calendar.DST_OFFSET)) * 0.001);

        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        dpWidth = displayMetrics.widthPixels / displayMetrics.density;

        if (wattFeedId < 0 || kWhFeelId < 0) {
            txtDebug.setText(getResources().getString(R.string.me_not_configured_text));
            txtDebug.setVisibility(View.VISIBLE);
        } else {
            mHandler.post(mGetFeedsRunner);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (getContext() != null) {
            HTTPClient.getInstance(getContext()).cancellAll(TAG);
        }
        mHandler.removeCallbacksAndMessages(null);
    }
}
