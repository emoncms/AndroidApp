package org.emoncms.myapps.settings;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.EditTextPreference;
import androidx.preference.PreferenceViewHolder;

import org.emoncms.myapps.R;

/**
 * Created by tamsin on 07/09/16.
 */
public class EditTextPreferenceWithValue extends EditTextPreference {

    public EditTextPreferenceWithValue(@NonNull Context context) {
        super(context);
        setLayoutResource(R.layout.preference_with_value);
    }

    public EditTextPreferenceWithValue(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.preference_with_value);
    }

    public EditTextPreferenceWithValue(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setLayoutResource(R.layout.preference_with_value);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        TextView textValue = (TextView) holder.findViewById(R.id.pref_value);
        if (textValue != null) {
            textValue.setText(getText());
        }
    }

    @Override
    public void setText(@Nullable String text) {
        super.setText(text);
        notifyChanged();
    }
}