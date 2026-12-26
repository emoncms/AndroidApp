package org.emoncms.myapps.chart;

import com.github.mikephil.charting.formatter.ValueFormatter;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class HoursMinutesXAxisValueFormatter extends ValueFormatter {

    private final ArrayList<String> labels;

    public HoursMinutesXAxisValueFormatter(ArrayList<String> labels) {
        this.labels = labels;
    }

    @Override
    public String getFormattedValue(float value) {
        int index = (int) value;
        if (index < 0 || index >= labels.size()) {
            return "";
        }
        DateFormat df = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(Long.parseLong(labels.get(index)));
        return df.format(cal.getTime());
    }
}
