package org.emoncms.myapps.settings;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import org.emoncms.myapps.BaseActivity;
import org.emoncms.myapps.EmonApplication;
import org.emoncms.myapps.R;

/**
 * Activity to handle settings
 */
public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setUpToolbar();
        setUpFragments();
        setUpAddNewAccount();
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

    private void setUpFragments() {
        String fragmentTag = getResources().getString(R.string.tag_settings_fragment);
        String accountsTag = getResources().getString(R.string.tag_accounts_fragment);
        Fragment fragAccounts = getSupportFragmentManager().findFragmentByTag(accountsTag);
        if (fragAccounts == null) {
            fragAccounts = new AccountListFragment();
        }

        Fragment frag = getSupportFragmentManager().findFragmentByTag(fragmentTag);
        if (frag == null) {
            frag = new AppSettingsFragment();
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.accounts, fragAccounts, accountsTag)
                .replace(R.id.prefs, frag, fragmentTag)
                .commit();
    }

    private void setUpAddNewAccount() {
        TextView addAccount = findViewById(R.id.add_account);
        addAccount.setOnClickListener(v -> addNewAccount());
    }

    private void addNewAccount() {
        String newAccountId = EmonApplication.get().addAccount();
        Log.d("Settings", "Opening New account " + newAccountId);

        Intent intent = new Intent(this, AccountSettingsActivity.class);
        intent.putExtra("account", newAccountId);
        startActivity(intent);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}