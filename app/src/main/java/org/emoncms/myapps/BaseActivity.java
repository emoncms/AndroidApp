package org.emoncms.myapps;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.os.LocaleListCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.PreferenceManager;

public class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );
        applyLanguagePreference(this);
        super.onCreate(savedInstanceState);
    }

    public static void applyLanguagePreference(Context context) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        String defaultVal = context.getString(R.string.setting_language);
        String lang = preferences.getString(defaultVal, defaultVal);

        LocaleListCompat targetLocales;
        if (lang == null || lang.isEmpty() || lang.equals(defaultVal)) {
            targetLocales = LocaleListCompat.getEmptyLocaleList();
        } else {
            targetLocales = LocaleListCompat.forLanguageTags(lang);
        }

        if (!targetLocales.equals(AppCompatDelegate.getApplicationLocales())) {
            AppCompatDelegate.setApplicationLocales(targetLocales);
        }
    }

    /**
     * Applies Android 15/16 edge-to-edge system bar and display cutout insets so content
     * is never hidden behind the status bar, navigation bar, or camera cutout.
     */
    protected void applySystemBarInsets(@Nullable View contentRoot, @Nullable View toolbar) {
        if (contentRoot == null) {
            return;
        }
        final int rootPaddingLeft = contentRoot.getPaddingLeft();
        final int rootPaddingTop = contentRoot.getPaddingTop();
        final int rootPaddingRight = contentRoot.getPaddingRight();
        final int rootPaddingBottom = contentRoot.getPaddingBottom();

        final int toolbarPaddingLeft = toolbar != null ? toolbar.getPaddingLeft() : 0;
        final int toolbarPaddingTop = toolbar != null ? toolbar.getPaddingTop() : 0;
        final int toolbarPaddingRight = toolbar != null ? toolbar.getPaddingRight() : 0;
        final int toolbarPaddingBottom = toolbar != null ? toolbar.getPaddingBottom() : 0;

        ViewCompat.setOnApplyWindowInsetsListener(contentRoot, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            if (toolbar != null) {
                toolbar.setPadding(
                        toolbarPaddingLeft + bars.left,
                        toolbarPaddingTop + bars.top,
                        toolbarPaddingRight + bars.right,
                        toolbarPaddingBottom);
                v.setPadding(
                        rootPaddingLeft,
                        rootPaddingTop,
                        rootPaddingRight,
                        rootPaddingBottom + bars.bottom);
            } else {
                v.setPadding(
                        rootPaddingLeft + bars.left,
                        rootPaddingTop + bars.top,
                        rootPaddingRight + bars.right,
                        rootPaddingBottom + bars.bottom);
            }
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(contentRoot);
    }
}
