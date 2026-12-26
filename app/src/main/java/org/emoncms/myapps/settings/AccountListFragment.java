package org.emoncms.myapps.settings;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.ListFragment;

import com.google.android.material.snackbar.Snackbar;

import org.emoncms.myapps.EmonApplication;
import org.emoncms.myapps.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment shows a list of the Accounts which have been added.
 * Clicking on account goes to prefs for that account.
 */
public class AccountListFragment extends ListFragment {

    private List<Account> accounts;
    private AccountAdaptor accountAdaptor;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadCurrentAccounts();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (EmonApplication.get().getAccounts().isEmpty()) {
            Snackbar snackbar = Snackbar.make(view, R.string.settings_add_one_account, Snackbar.LENGTH_INDEFINITE);
            View snackbarView = snackbar.getView();
            snackbarView.setBackgroundColor(Color.GRAY);
            snackbar.show();
        }
    }

    private void loadCurrentAccounts() {
        accounts = new ArrayList<>();

        for (String accountId : EmonApplication.get().getAccounts().keySet()) {
            accounts.add(new Account(accountId, EmonApplication.get().getAccounts().get(accountId)));
        }

        accountAdaptor = new AccountAdaptor(requireContext(), accounts);
        setListAdapter(accountAdaptor);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadCurrentAccounts();
    }

    private static class AccountAdaptor extends ArrayAdapter<Account> {
        AccountAdaptor(Context context, List<Account> objects) {
            super(context, R.layout.menu_item_account, objects);
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.menu_item_account, parent, false);
            }

            TextView url = convertView.findViewById(R.id.name);
            Account item = getItem(position);
            if (item != null) {
                url.setText(item.name);
            }

            return convertView;
        }
    }

    @Override
    public void onListItemClick(@NonNull ListView l, @NonNull View v, int pos, long id) {
        super.onListItemClick(l, v, pos, id);

        Intent intent = new Intent(requireContext(), AccountSettingsActivity.class);
        intent.putExtra("account", accounts.get(pos).id);
        startActivity(intent);
    }

    static class Account {
        final String id;
        final String name;

        Account(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }
}