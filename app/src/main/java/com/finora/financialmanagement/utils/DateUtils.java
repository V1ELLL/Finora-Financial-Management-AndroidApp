package com.finora.financialmanagement.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {

    public static String getCurrentDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    public static String getCurrentMonth() {
        return new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(new Date());
    }

    public static String getCurrentTime() {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
    }

    public static String formatIndonesianDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return "";

        String today = getCurrentDate();
        if (dateStr.equals(today)) return "Hari Ini";

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -1);
        String yesterday = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
        if (dateStr.equals(yesterday)) return "Kemarin";

        String[] parts = dateStr.split("-");
        if (parts.length != 3) return dateStr;

        String[] months = {
                "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
                "Jul", "Agt", "Sep", "Okt", "Nov", "Des"
        };

        try {
            int day = Integer.parseInt(parts[2]);
            int monthIdx = Integer.parseInt(parts[1]) - 1;
            String year = parts[0];
            String monthName = (monthIdx >= 0 && monthIdx < months.length) ? months[monthIdx] : parts[1];
            return day + " " + monthName + " " + year;
        } catch (Exception e) {
            return dateStr;
        }
    }
}
