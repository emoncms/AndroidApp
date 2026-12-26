package org.emoncms.myapps.chart;

import com.github.mikephil.charting.formatter.ValueFormatter;

import java.text.DecimalFormat;

public class IntegerYAxisValueFormatter extends ValueFormatter {

    private final DecimalFormat mFormat;

    public IntegerYAxisValueFormatter() {
        mFormat = new DecimalFormat("###,###,##0");
    }

    @Override
    public String getFormattedValue(float value) {
        return mFormat.format(value);
    }
}
