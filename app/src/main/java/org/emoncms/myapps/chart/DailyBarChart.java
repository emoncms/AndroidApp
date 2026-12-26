package org.emoncms.myapps.chart;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;

import org.emoncms.myapps.R;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * A Bar Chart
 */
public class DailyBarChart {

    private final BarChart barChart;
    private final Context context;

    private ArrayList<String> chartLabels;
    private final List<Double> chartValues;
    private int[] chartBarColours;

    private final BarData barData;

    private boolean showCost;
    private double powerCost = 0;

    public DailyBarChart(BarChart barChart, Context context) {
        this.barChart = barChart;
        this.context = context;

        chartLabels = new ArrayList<>();
        chartValues = new ArrayList<>();

        setFormatting();

        barData = createDataSet();
    }

    public ArrayList<String> getLabels() {
        return chartLabels;
    }

    public List<Double> getValues() {
        return chartValues;
    }

    public int[] getBarColours() {
        return chartBarColours;
    }

    public void setBarColours(int[] colours) {
        chartBarColours = colours;
    }

    public void setShowCost(boolean showCost) {
        this.showCost = showCost;
    }

    public void setPowerCost(double powerCost) {
        this.powerCost = powerCost;
    }

    public void clearData() {
        chartLabels.clear();
        chartValues.clear();
    }

    public void restoreData(ArrayList<String> savedChartLabels, double[] savedChartValues, int[] colours, int daysToDisplay) {
        if (validNonNullSavedData(savedChartLabels, savedChartValues)) {
            int tooMany = chartLabels.size() - daysToDisplay + 1;
            if (tooMany < 0) tooMany = 0;

            for (int i = 0; i < tooMany && !savedChartLabels.isEmpty(); i++) {
                savedChartLabels.remove(0);
            }

            chartLabels = savedChartLabels;

            for (int i = tooMany; i < chartLabels.size() && i < savedChartValues.length; i++) {
                chartValues.add(savedChartValues[i]);
            }
        }

        setBarColours(colours);
        refreshChart(0);
    }

    private boolean validNonNullSavedData(List<String> savedChartLabels, double[] savedChartValues) {
        return (savedChartLabels != null && savedChartValues != null
                && !savedChartLabels.isEmpty()
                && savedChartLabels.size() == savedChartValues.length);
    }

    /**
     * Adds a point at the end of the data set
     */
    public void addData(String label, double data) {
        chartLabels.add(label);
        chartValues.add(data);
    }

    public void refreshChart() {
        refreshChart(0);
    }

    public void refreshChart(int start) {
        BarDataSet dataSet = (BarDataSet) barData.getDataSetByLabel("kWh", true);
        if (dataSet == null) {
            return;
        }
        dataSet.clear();
        if (chartBarColours != null && chartBarColours.length > 0) {
            dataSet.setColors(chartBarColours);
        }

        for (int i = start; i < chartLabels.size() && i < chartValues.size(); i++) {
            barData.addEntry(new BarEntry(i, chartValues.get(i).floatValue()), 0);
        }
        XAxis xAxis2 = barChart.getXAxis();
        xAxis2.setValueFormatter(new LabelAxisFormatter(chartLabels));
        barChart.getXAxis().setLabelCount(chartLabels.size());
        notifyDataChanged();
    }

    private void notifyDataChanged() {
        BarDataSet dataSet = (BarDataSet) barData.getDataSetByLabel("kWh", true);
        if (dataSet != null) {
            dataSet.notifyDataSetChanged();
        }
        barData.notifyDataChanged();
        barChart.notifyDataSetChanged();
        barChart.invalidate();
    }

    private void setFormatting() {
        barChart.setDrawGridBackground(false);
        barChart.getLegend().setEnabled(false);
        barChart.getAxisLeft().setEnabled(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.setHardwareAccelerationEnabled(true);
        barChart.getDescription().setEnabled(false);
        barChart.setNoDataText("");
        barChart.setTouchEnabled(false);
        barChart.setExtraBottomOffset(2);

        XAxis xAxis2 = barChart.getXAxis();
        xAxis2.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis2.setTextColor(ContextCompat.getColor(context, R.color.lightGrey));
        xAxis2.setTextSize(context.getResources().getInteger(R.integer.chartValueTextSize));
        xAxis2.setDrawGridLines(false);
        xAxis2.setDrawAxisLine(false);
        xAxis2.setValueFormatter(new LabelAxisFormatter(chartLabels));
    }

    private BarData createDataSet() {
        ArrayList<BarEntry> entries = new ArrayList<>();
        BarData chart2BarData = new BarData();
        BarDataSet chart2DataSet = new BarDataSet(entries, "kWh");
        chart2DataSet.setColor(ContextCompat.getColor(context, R.color.colorAccent));
        chart2DataSet.setValueTextColor(ContextCompat.getColor(context, R.color.lightGrey));
        chart2DataSet.setValueTextSize(context.getResources().getInteger(R.integer.chartValueTextSize));
        chart2DataSet.setValueFormatter(new Chart2ValueFormatter());
        chart2BarData.addDataSet(chart2DataSet);
        barChart.setData(chart2BarData);
        return chart2BarData;
    }

    public class Chart2ValueFormatter extends ValueFormatter {

        private final DecimalFormat mFormat;

        public Chart2ValueFormatter() {
            mFormat = new DecimalFormat("###,###,##0.0"); // use one decimal
            mFormat.setNegativePrefix("");
        }

        @Override
        public String getFormattedValue(float value) {
            if (showCost) {
                value = value * (float) powerCost;
            }
            return mFormat.format(value);
        }
    }
}
