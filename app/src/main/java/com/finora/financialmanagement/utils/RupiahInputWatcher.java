package com.finora.financialmanagement.utils;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class RupiahInputWatcher implements TextWatcher {

    private final EditText editText;
    private String current = "";

    public RupiahInputWatcher(EditText editText) {
        this.editText = editText;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {}

    @Override
    public void afterTextChanged(Editable s) {
        if (s.toString().equals(current)) return;

        editText.removeTextChangedListener(this);

        String cleanString = s.toString().replaceAll("[^0-9]", "");

        if (cleanString.isEmpty()) {
            current = "";
            editText.setText("");
            editText.addTextChangedListener(this);
            return;
        }

        // Prevent overflow
        if (cleanString.length() > 15) {
            cleanString = cleanString.substring(0, 15);
        }

        try {
            long parsed = Long.parseLong(cleanString);
            DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.GERMANY);
            symbols.setGroupingSeparator('.');
            DecimalFormat formatter = new DecimalFormat("#,###", symbols);
            String formatted = formatter.format(parsed);

            current = formatted;
            editText.setText(formatted);
            editText.setSelection(formatted.length());
        } catch (NumberFormatException ignored) {
        }

        editText.addTextChangedListener(this);
    }

    /**
     * Get the raw numeric value from an EditText.
     */
    public static long getRawValue(EditText editText) {
        if (editText == null || editText.getText() == null) return 0;
        String text = editText.getText().toString().replaceAll("[^0-9]", "");
        if (text.isEmpty()) return 0;
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Format a long amount with dot thousands separator (without "Rp" prefix).
     */
    public static String formatNumber(long amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.GERMANY);
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(amount);
    }

    /**
     * Attach a RupiahInputWatcher to an EditText.
     */
    public static void attach(EditText editText) {
        if (editText != null) {
            editText.addTextChangedListener(new RupiahInputWatcher(editText));
        }
    }
}
