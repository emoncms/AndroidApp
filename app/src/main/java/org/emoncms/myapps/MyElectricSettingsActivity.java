package org.emoncms.myapps;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.IntentCompat;
import androidx.fragment.app.Fragment;

import org.emoncms.myapps.myelectric.MyElectricSettings;

/**
 * Activity just handles feed settings an instance of my electric.
 * Needs to know which instance it is dealing with!
 */
public class MyElectricSettingsActivity extends BaseActivity {

    private MyElectricSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MyElectricSettings passedSettings = IntentCompat.getParcelableExtra(
                getIntent(), "settings", MyElectricSettings.class);
        if (passedSettings != null) {
            settings = passedSettings;
        } else {
            String defaultName = getResources().getString(R.string.settings_title_page_name_default);
            settings = new MyElectricSettings(0, defaultName, -1, -1, "1", "0", "£", "");
        }

        setContentView(R.layout.activity_ms_settings);
        setUpToolbar();
        setUpFragments();
    }

    private void setUpToolbar() {
        Toolbar toolbar = findViewById(R.id.main_toolbar);
        setSupportActionBar(toolbar);
        applySystemBarInsets(findViewById(R.id.root_container), toolbar);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.settings);
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.page_settings, menu);
        return true;
    }

    private void setUpFragments() {
        String fragmentTag = getResources().getString(R.string.tag_settings_fragment);

        Fragment frag = getSupportFragmentManager().findFragmentByTag(fragmentTag + settings.getId());
        if (frag == null) {
            frag = new MyElectricSettingsFragment();
            Bundle bundle = new Bundle();
            bundle.putParcelable("settings", settings);
            frag.setArguments(bundle);
        }

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.prefs, frag, fragmentTag)
                .commit();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_delete_page) {
            deletePage();
            return true;
        } else if (itemId == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void deletePage() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        builder.setTitle(R.string.settings_title_delete_page);
        builder.setMessage(R.string.settings_confirm_delete_page);
        builder.setPositiveButton(R.string.ok, (dialogInterface, i) -> {
            EmonApplication.get().removePage(settings);
            settings.setDeleted();
            getOnBackPressedDispatcher().onBackPressed();
        });
        builder.setNegativeButton(R.string.cancel, null);
        builder.show();
    }
}