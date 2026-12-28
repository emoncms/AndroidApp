package org.emoncms.myapps.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import org.emoncms.myapps.BaseActivity;
import org.emoncms.myapps.EmonApplication;
import org.emoncms.myapps.R;

/**
 * Activity to handle settings
 */
public class AccountSettingsActivity extends BaseActivity {

    private String account;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle extras = getIntent().getExtras();
        account = extras != null ? extras.getString("account") : null;
        if (account == null) {
            finish();
            return;
        }

        setContentView(R.layout.activity_account_settings);
        setUpToolbar();
        if (savedInstanceState == null) {
            setUpFragments();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.account_settings, menu);
        return true;
    }

    private void setUpToolbar() {
        Toolbar toolbar = findViewById(R.id.main_toolbar);
        setSupportActionBar(toolbar);
        applySystemBarInsets(findViewById(R.id.root_container), toolbar);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.account_settings);
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setUpFragments() {
        String accountsSettingsTag = "account_settings_fragment";
        Fragment fragAccounts = new AccountSettingsFragment();

        // Pass this on as it contains accountId
        fragAccounts.setArguments(getIntent().getExtras());

        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.prefs, fragAccounts, accountsSettingsTag);
        transaction.commit();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_delete_account) {
            deleteAccount();
            return true;
        } else if (itemId == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void deleteAccount() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        builder.setTitle(R.string.settings_title_delete_account);
        builder.setMessage(R.string.settings_confirm_delete_account);
        builder.setPositiveButton(R.string.ok, (dialogInterface, i) -> {
            SharedPreferences settings = getSharedPreferences("emoncms_account_" + account, Context.MODE_PRIVATE);
            settings.edit().clear().apply();
            // Update main setting
            EmonApplication.get().removeAccount(account);
            // Go back to the settings page
            getOnBackPressedDispatcher().onBackPressed();
        });
        builder.setNegativeButton(R.string.cancel, null);
        builder.show();
    }
}