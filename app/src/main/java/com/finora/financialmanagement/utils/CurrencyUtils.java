package com.finora.financialmanagement.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class CurrencyUtils {

    public static String formatRupiah(double amount, boolean showPlus) {
        boolean isNegative = amount < 0;
        long absVal = Math.round(Math.abs(amount));

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.GERMANY);
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        String formatted = formatter.format(absVal);

        if (isNegative) {
            return "-Rp" + formatted;
        } else if (showPlus && amount > 0) {
            return "+Rp" + formatted;
        } else {
            return "Rp" + formatted;
        }
    }

    public static String formatRupiah(double amount) {
        return formatRupiah(amount, false);
    }

    public static double parseRupiah(String input) {
        if (input == null || input.trim().isEmpty()) return 0;
        String clean = input.replaceAll("[^0-9]", "");
        try {
            return Double.parseDouble(clean);
        } catch (Exception e) {
            return 0;
        }
    }
}
