package org.emoncms.myapps.settings;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.List;

/**
 * Adaptor to show a list of feeds
 */
public class FeedSpinnerAdapter extends ArrayAdapter<String> {

    private final List<String> feedNames;
    private final List<Integer> feedIds;

    public FeedSpinnerAdapter(Context context, int resource, List<Integer> feedIds, List<String> feedNames) {
        super(context, resource, feedNames);
        this.feedNames = feedNames;
        this.feedIds = feedIds;
    }

    @Override
    public long getItemId(int position) {
        return feedIds.get(position);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        TextView textView = (TextView) super.getView(position, convertView, parent);
        textView.setText(feedNames.get(position));
        return textView;
    }

}
