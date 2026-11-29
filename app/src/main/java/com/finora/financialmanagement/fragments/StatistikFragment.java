package com.finora.financialmanagement.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.database.DatabaseHelper;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.CategoryExpense;
import com.finora.financialmanagement.models.Transaction;
import com.finora.financialmanagement.utils.BarChartView;
import com.finora.financialmanagement.utils.CurrencyUtils;
import com.finora.financialmanagement.utils.DateUtils;
import com.finora.financialmanagement.utils.DonutChartView;
import com.finora.financialmanagement.utils.FinanceUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StatistikFragment extends Fragment {

    private DatabaseHelper db;
    private TextView tabMonth;
    private TextView tabWeek;
    private TextView tabYear;

    private TextView tvCashflowLabel;
    private TextView tvNetBadge;
    private TextView tvTotalIncome;
    private TextView tvTotalExpense;

    private DonutChartView donutChart;
    private LinearLayout llCategoryLegend;
    private TextView tvNoExpense;
    private BarChartView barChart;

    private String selectedPeriod = "month"; // month, week, year

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_statistik, container, false);
        db = DatabaseHelper.getInstance(requireContext());

        tabMonth = view.findViewById(R.id.tab_month);
        tabWeek = view.findViewById(R.id.tab_week);
        tabYear = view.findViewById(R.id.tab_year);

        tvCashflowLabel = view.findViewById(R.id.tv_cashflow_label);
        tvNetBadge = view.findViewById(R.id.tv_net_badge);
        tvTotalIncome = view.findViewById(R.id.tv_total_income_stat);
        tvTotalExpense = view.findViewById(R.id.tv_total_expense_stat);

        donutChart = view.findViewById(R.id.donut_chart);
        llCategoryLegend = view.findViewById(R.id.ll_category_legend);
        tvNoExpense = view.findViewById(R.id.tv_no_expense);
        barChart = view.findViewById(R.id.bar_chart);

        tabMonth.setOnClickListener(v -> setPeriod("month"));
        tabWeek.setOnClickListener(v -> setPeriod("week"));
        tabYear.setOnClickListener(v -> setPeriod("year"));

        loadData();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void setPeriod(String period) {
        selectedPeriod = period;
        loadData();
    }

    public void loadData() {
        if (!isAdded()) return;

        updateTabStyles();

        List<Transaction> allTx = db.getTransactions();
        List<Category> allCats = db.getCategories();

        String startDate = null;
        String endDate = DateUtils.getCurrentDate();
        SimpleDateFormat ymd = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();

        if ("week".equals(selectedPeriod)) {
            tvCashflowLabel.setText("Arus Kas (7 Hari Terakhir)");
            cal.add(Calendar.DAY_OF_YEAR, -7);
            startDate = ymd.format(cal.getTime());
        } else if ("year".equals(selectedPeriod)) {
            String curYear = new SimpleDateFormat("yyyy", Locale.getDefault()).format(new Date());
            tvCashflowLabel.setText("Arus Kas (Tahun " + curYear + ")");
            startDate = curYear + "-01-01";
        } else {
            String curMonth = DateUtils.getCurrentMonth();
            tvCashflowLabel.setText("Arus Kas (Bulan Ini)");
            startDate = curMonth + "-01";
        }

        // Cashflow
        FinanceUtils.Cashflow cf = FinanceUtils.calculateCashflow(allTx, startDate, endDate);
        tvTotalIncome.setText("+" + CurrencyUtils.formatRupiah(cf.income));
        tvTotalExpense.setText("-" + CurrencyUtils.formatRupiah(cf.expense));

        if (cf.net >= 0) {
            tvNetBadge.setText("Surplus: " + CurrencyUtils.formatRupiah(cf.net));
            tvNetBadge.setTextColor(Color.parseColor("#16A34A"));
            tvNetBadge.setBackgroundResource(R.drawable.bg_income_chip);
        } else {
            tvNetBadge.setText("Defisit: " + CurrencyUtils.formatRupiah(cf.net));
            tvNetBadge.setTextColor(Color.parseColor("#DC2626"));
            tvNetBadge.setBackgroundResource(R.drawable.bg_expense_chip);
        }

        // Category Expenses & Donut Chart
        List<CategoryExpense> catExpenses = FinanceUtils.calculateCategoryExpenses(allTx, allCats, startDate, endDate);
        donutChart.setTotalExpense(cf.expense);
        donutChart.setData(catExpenses);

        llCategoryLegend.removeAllViews();
        if (catExpenses.isEmpty()) {
            tvNoExpense.setVisibility(View.VISIBLE);
        } else {
            tvNoExpense.setVisibility(View.GONE);
            LayoutInflater inflater = LayoutInflater.from(requireContext());
            for (CategoryExpense ce : catExpenses) {
                View row = inflater.inflate(R.layout.item_category_stat, llCategoryLegend, false);
                View vColor = row.findViewById(R.id.v_cat_color);
                TextView tvName = row.findViewById(R.id.tv_stat_cat_name);
                TextView tvPct = row.findViewById(R.id.tv_stat_cat_percent);
                TextView tvAmt = row.findViewById(R.id.tv_stat_cat_amount);

                try {
                    vColor.setBackgroundColor(Color.parseColor(ce.getColor()));
                } catch (Exception ignored) {}

                tvName.setText(ce.getName() + " (" + ce.getCount() + " tx)");
                tvPct.setText(ce.getPercentage() + "%");
                tvAmt.setText(CurrencyUtils.formatRupiah(ce.getAmount()));

                llCategoryLegend.addView(row);
            }
        }

        // Bar Chart - 7-Day Trend
        setup7DayTrend(allTx);
    }

    private void updateTabStyles() {
        tabMonth.setBackgroundResource("month".equals(selectedPeriod) ? R.drawable.bg_segment_selected : 0);
        tabWeek.setBackgroundResource("week".equals(selectedPeriod) ? R.drawable.bg_segment_selected : 0);
        tabYear.setBackgroundResource("year".equals(selectedPeriod) ? R.drawable.bg_segment_selected : 0);

        int activeColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.finora_blue);
        int inactiveColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_secondary);

        tabMonth.setTextColor("month".equals(selectedPeriod) ? activeColor : inactiveColor);
        tabWeek.setTextColor("week".equals(selectedPeriod) ? activeColor : inactiveColor);
        tabYear.setTextColor("year".equals(selectedPeriod) ? activeColor : inactiveColor);
    }

    private void setup7DayTrend(List<Transaction> allTx) {
        List<Double> dailyVals = new ArrayList<>();
        List<String> dailyLabels = new ArrayList<>();

        SimpleDateFormat ymd = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", new Locale("id", "ID"));

        for (int i = 6; i >= 0; i--) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_YEAR, -i);
            String dateStr = ymd.format(c.getTime());
            String label = dayFormat.format(c.getTime());

            double daySum = 0;
            for (Transaction t : allTx) {
                if ("expense".equals(t.getType()) && dateStr.equals(t.getDate())) {
                    daySum += t.getAmount();
                }
            }
            dailyVals.add(daySum);
            dailyLabels.add(label);
        }

        barChart.setData(dailyVals, dailyLabels);
    }
}
