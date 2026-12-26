package org.emoncms.myapps.chart;

import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;

public class LabelAxisFormatter extends ValueFormatter {

    private final ArrayList<String> labels;

    public LabelAxisFormatter(ArrayList<String> labels) {
        this.labels = labels;
    }

    @Override
    public String getFormattedValue(float value) {
        int index = (int) value;
        if (index < 0 || index >= labels.size()) {
            return "";
        }
        return labels.get(index);
    }
}
