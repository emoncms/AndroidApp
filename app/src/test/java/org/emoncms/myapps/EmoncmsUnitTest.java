package org.emoncms.myapps;

import org.emoncms.myapps.chart.HoursMinutesXAxisValueFormatter;
import org.emoncms.myapps.chart.IntegerYAxisValueFormatter;
import org.emoncms.myapps.chart.LabelAxisFormatter;
import org.emoncms.myapps.settings.AccountSettingsFragment;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class EmoncmsUnitTest {

    @Test
    public void parseQrCode_httpsValidUrl() {
        AccountSettingsFragment.QrCodeConfig config = AccountSettingsFragment.parseQrCode(
                "https://emoncms.org/app?readkey=abc123def456#myelectric");
        assertNotNull(config);
        assertTrue(config.useSsl);
        assertEquals("emoncms.org", config.url);
        assertEquals("abc123def456", config.apiKey);
    }

    @Test
    public void parseQrCode_httpLocalServer() {
        AccountSettingsFragment.QrCodeConfig config = AccountSettingsFragment.parseQrCode(
                "http://192.168.1.50/emoncms/app?readkey=deadbeef01#myelectric");
        assertNotNull(config);
        assertFalse(config.useSsl);
        assertEquals("192.168.1.50/emoncms", config.url);
        assertEquals("deadbeef01", config.apiKey);
    }

    @Test
    public void parseQrCode_invalidUrlReturnsNull() {
        assertNull(AccountSettingsFragment.parseQrCode("https://example.com"));
        assertNull(AccountSettingsFragment.parseQrCode(null));
    }

    @Test
    public void chartFormatters_handleOutOfBoundsSafely() {
        ArrayList<String> labels = new ArrayList<>(Arrays.asList("Mo", "Tu", "We"));
        LabelAxisFormatter labelFormatter = new LabelAxisFormatter(labels);
        assertEquals("Mo", labelFormatter.getFormattedValue(0f));
        assertEquals("We", labelFormatter.getFormattedValue(2f));
        assertEquals("", labelFormatter.getFormattedValue(-1f));
        assertEquals("", labelFormatter.getFormattedValue(5f));

        ArrayList<String> timestamps = new ArrayList<>(Arrays.asList("1700000000000"));
        HoursMinutesXAxisValueFormatter timeFormatter = new HoursMinutesXAxisValueFormatter(timestamps);
        assertEquals(5, timeFormatter.getFormattedValue(0f).length());
        assertEquals("", timeFormatter.getFormattedValue(-1f));
        assertEquals("", timeFormatter.getFormattedValue(3f));

        IntegerYAxisValueFormatter yFormatter = new IntegerYAxisValueFormatter();
        assertEquals("1,250", yFormatter.getFormattedValue(1250.4f));
    }

    @Test
    public void utilsIsNumeric_validatesNumbers() {
        assertTrue(Utils.isNumeric("42.5"));
        assertTrue(Utils.isNumeric("-10"));
        assertFalse(Utils.isNumeric("null"));
        assertFalse(Utils.isNumeric(""));
    }
}
