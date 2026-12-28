package org.emoncms.myapps;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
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
import android.view.View.OnClickListener;
import android.view.View.OnLayoutChangeListener;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.os.BundleCompat;
import androidx.core.os.ConfigurationCompat;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.google.android.material.snackbar.Snackbar;

import org.emoncms.myapps.chart.DailyBarChart;
import org.emoncms.myapps.chart.FeedDataLoader;
import org.emoncms.myapps.chart.MyElectricDataManager;
import org.emoncms.myapps.chart.PowerChart;
import org.emoncms.myapps.chart.PowerChartDataLoader;
import org.emoncms.myapps.chart.PowerNowDataLoader;
import org.emoncms.myapps.chart.UseByDayDataLoader;
import org.emoncms.myapps.myelectric.MyElectricSettings;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Currency;
import java.util.Locale;

/**
 * Handles UI components for MyElectric
 */
public class MyElectricMainFragment extends Fragment implements MyElectricDataManager {

    static final int dailyChartUpdateInterval = 60000;

    private String emonCmsUrl;
    private String emonCmsApiKey;

    private MyElectricSettings myElectricSettings;

    private PowerChart powerChart;
    private DailyBarChart dailyUsageBarChart;
    private int daysToDisplay;

    private TextView txtPower;
    private TextView txtUseToday;

    private TextView txtPowerUnits;
    private TextView txtUseTodayUnits;

    private SwitchCompat costSwitch;
    private final Handler mHandler = new Handler(Looper.getMainLooper());

    long timezone = 0;

    long nextDailyChartUpdate = 0;

    double toYesterdayPowerUsagekWh;
    float totalPowerUsagekWh;

    double powerNowWatts = 0;
    double powerTodaykWh = 0;

    private boolean blnShowCost = false;

    private View rootView;
    private Snackbar snackbar;

    private FeedDataLoader mGetFeedsRunner;
    private PowerChartDataLoader mGetPowerHistoryRunner;
    private Runnable mGetPowerRunner;
    private UseByDayDataLoader mGetUsageByDayRunner;

    private boolean isMessage = false;

    public static MyElectricMainFragment newInstance(MyElectricSettings settings) {
        MyElectricMainFragment yf = new MyElectricMainFragment();
        Log.d("emon-me", "Making new instance " + settings);

        Bundle args = new Bundle();
        args.putParcelable("settings", settings);
        yf.setArguments(args);
        return yf;
    }

    private Locale getCurrentLocale() {
        if (!isAdded()) {
            return Locale.getDefault();
        }
        Locale locale = ConfigurationCompat.getLocales(getResources().getConfiguration()).get(0);
        return locale != null ? locale : Locale.getDefault();
    }

    private void updateTextFields() {
        if (getActivity() != null && isAdded()) {
            Locale locale = getCurrentLocale();
            if (blnShowCost) {
                txtPower.setText(String.format(locale, "%.2f/h", (powerNowWatts * 0.001) * myElectricSettings.getUnitCostFloat()));
                txtUseToday.setText(String.format(locale, "%.2f", powerTodaykWh * myElectricSettings.getUnitCostFloat()));

                String powerCostSymbol = myElectricSettings.getCostSymbol();
                try {
                    if ("0".equals(powerCostSymbol)) {
                        powerCostSymbol = Currency.getInstance(Locale.getDefault()).getSymbol();
                    }
                    if ("custom".equals(powerCostSymbol)) {
                        powerCostSymbol = myElectricSettings.getCustomCurrencySymbol();
                    }
                } catch (IllegalArgumentException e) {
                    powerCostSymbol = "£";
                }

                txtPowerUnits.setText(powerCostSymbol);
                txtUseTodayUnits.setText(powerCostSymbol);

            } else {
                txtPower.setText(String.format(locale, "%.0f", powerNowWatts));
                txtUseToday.setText(String.format(locale, "%.1f", powerTodaykWh));

                txtPowerUnits.setText("W");
                txtUseTodayUnits.setText("kWh");
            }
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null && args.containsKey("settings")) {
            myElectricSettings = BundleCompat.getParcelable(args, "settings", MyElectricSettings.class);
        }

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(requireContext());
        if (sp.contains("show_cost")) {
            blnShowCost = sp.getBoolean("show_cost", false);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.me_fragment, container, false);
        return rootView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.addOnLayoutChangeListener(new OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (v.getWidth() != 0 && isAdded()) {
                    DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
                    setDaysToDisplay(v.getWidth(), displayMetrics.density);
                }
            }
        });

        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.me_menu, menu);
                MenuItem costItem = menu.findItem(R.id.cost_switch);
                if (costItem != null && costItem.getActionView() instanceof SwitchCompat) {
                    costSwitch = (SwitchCompat) costItem.getActionView();
                    costSwitch.setOnCheckedChangeListener(null);
                    costSwitch.setChecked(blnShowCost);
                    costSwitch.setOnCheckedChangeListener(checkedChangedListener);
                }
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);

        timezone = (long) Math.floor((Calendar.getInstance().get(Calendar.ZONE_OFFSET) + Calendar.getInstance().get(Calendar.DST_OFFSET)) * 0.001);

        TextView txtPageName = view.findViewById(R.id.pageName);
        if (myElectricSettings != null) {
            txtPageName.setText(myElectricSettings.getName());
        }

        txtPower = view.findViewById(R.id.txtPower);
        txtUseToday = view.findViewById(R.id.txtUseToday);

        txtPowerUnits = view.findViewById(R.id.powerUnits);
        txtUseTodayUnits = view.findViewById(R.id.useTodayUnits);
        Button power3hButton = view.findViewById(R.id.btnChart1_3H);
        Button power6hButton = view.findViewById(R.id.btnChart1_6H);
        Button power1dButton = view.findViewById(R.id.btnChart1_D);
        Button power1wButton = view.findViewById(R.id.btnChart1_W);
        Button power1mButton = view.findViewById(R.id.btnChart1_M);

        power3hButton.setOnClickListener(buttonListener);
        power6hButton.setOnClickListener(buttonListener);
        power1dButton.setOnClickListener(buttonListener);
        power1wButton.setOnClickListener(buttonListener);
        power1mButton.setOnClickListener(buttonListener);

        powerChart = new PowerChart((LineChart) view.findViewById(R.id.chart1), requireContext());
        dailyUsageBarChart = new DailyBarChart((BarChart) view.findViewById(R.id.chart2), requireContext());
        dailyUsageBarChart.setShowCost(blnShowCost);
        if (myElectricSettings != null) {
            dailyUsageBarChart.setPowerCost(myElectricSettings.getUnitCostFloat());
        }

        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        setDaysToDisplay(displayMetrics.widthPixels, displayMetrics.density);

        setUpCharts(savedInstanceState);
    }

    private void loadConfig() {
        SharedPreferences sp = EmonApplication.get().getSharedPreferences(EmonApplication.get().getCurrentAccount());
        emonCmsUrl = sp.getBoolean(getString(R.string.setting_usessl), false) ? "https://" : "http://";
        emonCmsUrl += sp.getString(getString(R.string.setting_url), "emoncms.org");
        emonCmsApiKey = sp.getString(getString(R.string.setting_apikey), null);
    }

    private void setDaysToDisplay(int width, float density) {
        daysToDisplay = Math.max(1, Math.round((width / density) / 52) - 1);
        if (mGetUsageByDayRunner != null) {
            mGetUsageByDayRunner.setDaysToDisplay(daysToDisplay);
        }
    }

    private void setUpCharts(@Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null && myElectricSettings != null) {
            powerChart.setChartLength(savedInstanceState.getInt("power_graph_length", -6));
            powerNowWatts = savedInstanceState.getDouble("power_now", 0);
            powerTodaykWh = savedInstanceState.getDouble("power_today", 0);

            int[] chart2Colors = savedInstanceState.getIntArray("chart2_colors");

            updateTextFields();

            // Put stored data back in the charts
            int lastPowerFeedId = savedInstanceState.getInt("power_feed_id");
            if (lastPowerFeedId > 0 && lastPowerFeedId == myElectricSettings.getPowerFeedId()) {
                ArrayList<String> chartLabels = savedInstanceState.getStringArrayList("chart1_labels");
                double[] savedChart1Values = savedInstanceState.getDoubleArray("chart1_values");
                powerChart.restoreData(chartLabels, savedChart1Values);
            }

            int lastUseFeedId = savedInstanceState.getInt("use_feed_id");
            if (lastUseFeedId > 0 && lastUseFeedId == myElectricSettings.getUseFeedId()) {
                double[] savedChart2Values = savedInstanceState.getDoubleArray("chart2_values");
                ArrayList<String> chart2Labels = savedInstanceState.getStringArrayList("chart2_labels");
                dailyUsageBarChart.restoreData(chart2Labels, savedChart2Values, chart2Colors, daysToDisplay);
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (powerChart == null || dailyUsageBarChart == null || myElectricSettings == null) {
            return;
        }

        outState.putInt("power_graph_length", powerChart.getChartLength());
        outState.putDouble("power_now", powerNowWatts);
        outState.putDouble("power_today", powerTodaykWh);

        outState.putInt("power_feed_id", myElectricSettings.getPowerFeedId());
        outState.putInt("use_feed_id", myElectricSettings.getUseFeedId());

        outState.putParcelable("settings", myElectricSettings);
        outState.putIntArray("chart2_colors", dailyUsageBarChart.getBarColours());

        double[] values = new double[powerChart.getValues().size()];
        for (int i = 0; i < powerChart.getValues().size(); i++) {
            values[i] = powerChart.getValues().get(i);
        }

        outState.putStringArrayList("chart1_labels", powerChart.getLabels());
        outState.putDoubleArray("chart1_values", values);

        values = new double[dailyUsageBarChart.getValues().size()];
        for (int i = 0; i < dailyUsageBarChart.getValues().size(); i++) {
            values[i] = dailyUsageBarChart.getValues().get(i);
        }

        outState.putStringArrayList("chart2_labels", dailyUsageBarChart.getLabels());
        outState.putDoubleArray("chart2_values", values);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (myElectricSettings == null) {
            return;
        }
        clearMessage();
        loadConfig();

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(requireContext());
        blnShowCost = sp.getBoolean("show_cost", false);
        dailyUsageBarChart.setShowCost(blnShowCost);
        dailyUsageBarChart.setPowerCost(myElectricSettings.getUnitCostFloat());
        if (costSwitch != null) {
            costSwitch.setChecked(blnShowCost);
        }

        mGetPowerHistoryRunner = new PowerChartDataLoader(powerChart, requireContext(), this);
        mGetFeedsRunner = new FeedDataLoader(requireContext(), this);
        mGetPowerRunner = new PowerNowDataLoader(requireContext(), this);
        mGetUsageByDayRunner = new UseByDayDataLoader(requireContext(), this, dailyUsageBarChart);
        mGetUsageByDayRunner.setDaysToDisplay(daysToDisplay);

        if (emonCmsApiKey == null || emonCmsApiKey.isEmpty() || emonCmsUrl == null || emonCmsUrl.isEmpty()) {
            showMessage(R.string.server_not_configured);
        } else if (myElectricSettings.getPowerFeedId() == -1 || myElectricSettings.getUseFeedId() == -1) {
            mHandler.post(mGetFeedsRunner);
        } else if (myElectricSettings.getPowerFeedId() >= 0 && myElectricSettings.getUseFeedId() >= 0) {
            clearMessage();
            mHandler.post(mGetPowerRunner);
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (hidden) {
            clearMessage();
        }
        super.onHiddenChanged(hidden);
    }

    @Override
    public void onPause() {
        super.onPause();
        clearMessage();
        if (getContext() != null && myElectricSettings != null) {
            HTTPClient.getInstance(getContext()).cancellAll(getPageTag());
        }
        mHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onDestroyView() {
        clearMessage();
        snackbar = null;
        rootView = null;
        super.onDestroyView();
    }

    private final CompoundButton.OnCheckedChangeListener checkedChangedListener = (buttonView, isChecked) -> {
        blnShowCost = isChecked;
        if (getContext() != null) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getContext());
            sp.edit().putBoolean("show_cost", blnShowCost).apply();
        }
        dailyUsageBarChart.setShowCost(blnShowCost);
        dailyUsageBarChart.refreshChart();
        updateTextFields();
    };

    private final OnClickListener buttonListener = new OnClickListener() {
        public void onClick(View v) {
            int id = v.getId();
            if (id == R.id.btnChart1_3H) {
                powerChart.setChartLength(-3);
            } else if (id == R.id.btnChart1_6H) {
                powerChart.setChartLength(-6);
            } else if (id == R.id.btnChart1_D) {
                powerChart.setChartLength(-24);
            } else if (id == R.id.btnChart1_W) {
                powerChart.setChartLength(-168); // 7 * 24
            } else if (id == R.id.btnChart1_M) { // 4 Weeks
                powerChart.setChartLength(-720); // 30 * 24
            }
            if (getContext() != null) {
                HTTPClient.getInstance(getContext()).cancellAll(getPageTag());
            }
            mHandler.removeCallbacksAndMessages(null);
            if (mGetPowerHistoryRunner != null) {
                mHandler.post(mGetPowerHistoryRunner);
            }
        }
    };

    @Override
    public void loadPowerNow(int delay) {
        if (isResumed() && mGetPowerRunner != null) {
            mHandler.postDelayed(mGetPowerRunner, delay);
        }
    }

    @Override
    public void loadPowerHistory(int delay) {
        if (isResumed() && mGetPowerHistoryRunner != null) {
            mHandler.postDelayed(mGetPowerHistoryRunner, delay);
        }
    }

    @Override
    public boolean loadUseHistory(int delay) {
        if (isResumed() && mGetUsageByDayRunner != null
                && Calendar.getInstance().getTimeInMillis() > nextDailyChartUpdate) {
            nextDailyChartUpdate = Calendar.getInstance().getTimeInMillis() + dailyChartUpdateInterval;
            mHandler.postDelayed(mGetUsageByDayRunner, delay);
            return true;
        }
        return false;
    }

    @Override
    public void loadFeeds(int delay) {
        if (isResumed() && mGetFeedsRunner != null) {
            mHandler.postDelayed(mGetFeedsRunner, delay);
        }
    }

    private Snackbar getSnackbar() {
        if (snackbar == null && rootView != null && !this.isDetached()
                && findSuitableParent(rootView.findViewById(R.id.mefrag)) != null) {
            snackbar = Snackbar.make(rootView.findViewById(R.id.mefrag), R.string.connection_error, Snackbar.LENGTH_INDEFINITE);
            View snackbarView = snackbar.getView();
            snackbarView.setBackgroundColor(Color.GRAY);
            TextView tv = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
            if (tv != null) {
                tv.setMaxLines(5);
                tv.setTypeface(null, Typeface.BOLD);
            }
        }
        return snackbar;
    }

    private static ViewGroup findSuitableParent(View view) {
        ViewGroup fallback = null;
        do {
            if (view instanceof CoordinatorLayout) {
                // We've found a CoordinatorLayout, use it
                return (ViewGroup) view;
            } else if (view instanceof FrameLayout) {
                if (view.getId() == android.R.id.content) {
                    // If we've hit the decor content view, then we didn't find a CoL in the
                    // hierarchy, so use it.
                    return (ViewGroup) view;
                } else {
                    // It's not the content view but we'll use it as our fallback
                    fallback = (ViewGroup) view;
                }
            }

            if (view != null) {
                // Else, we will loop and crawl up the view hierarchy and try to find a parent
                final ViewParent parent = view.getParent();
                view = parent instanceof View ? (View) parent : null;
            }
        } while (view != null);

        // If we reach here then we didn't find a CoL or a suitable content view so we'll fallback
        return fallback;
    }

    @Override
    public void showMessage(String message) {
        isMessage = true;
        if (myElectricSettings != null) {
            Log.d("me", "showing message " + myElectricSettings.getName() + " - " + message);
        }
        Snackbar sb = getSnackbar();
        if (sb != null) {
            sb.setText(message);
            if (isResumed()) {
                sb.show();
            }
        }
    }

    @Override
    public void showMessage(int message) {
        isMessage = true;
        if (myElectricSettings != null) {
            Log.d("me", "showing message " + myElectricSettings.getName() + " - " + message);
        }

        Snackbar sb = getSnackbar();
        if (sb != null) {
            sb.setText(message);
            if (isResumed()) {
                sb.show();
            }
        }
    }

    @Override
    public void clearMessage() {
        isMessage = false;
        if (snackbar != null && snackbar.isShown()) {
            snackbar.dismiss();
        }
    }

    @Override
    public String getEmonCmsUrl() {
        return emonCmsUrl;
    }

    @Override
    public String getEmoncmsApikey() {
        return emonCmsApiKey;
    }

    @Override
    public void setFeedIds(int flowId, int useId) {
        myElectricSettings.setPowerFeedId(flowId);
        myElectricSettings.setUseFeedId(useId);
    }

    @Override
    public void setCurrentValues(float powerNowWatts, float totalPowerUsagekWh) {
        this.powerNowWatts = powerNowWatts;
        this.totalPowerUsagekWh = totalPowerUsagekWh;

        if (toYesterdayPowerUsagekWh > 0) {
            this.powerTodaykWh = totalPowerUsagekWh - toYesterdayPowerUsagekWh;
        }
        updateTextFields();
    }

    @Override
    public float getTotalUsagekWh() {
        return totalPowerUsagekWh;
    }

    @Override
    public void setUseToYesterday(float useToYesterdaykWh) {
        this.toYesterdayPowerUsagekWh = useToYesterdaykWh;
        this.powerTodaykWh = totalPowerUsagekWh - toYesterdayPowerUsagekWh;
        updateTextFields();
    }

    @Override
    public String getPageTag() {
        return EmonApplication.get().getCurrentAccount() + myElectricSettings.getName();
    }

    @Override
    public MyElectricSettings getSettings() {
        return myElectricSettings;
    }
}
