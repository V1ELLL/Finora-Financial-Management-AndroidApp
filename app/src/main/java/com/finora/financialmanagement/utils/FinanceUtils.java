package com.finora.financialmanagement.utils;

import com.finora.financialmanagement.models.Budget;
import com.finora.financialmanagement.models.BudgetAnalysis;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.CategoryExpense;
import com.finora.financialmanagement.models.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FinanceUtils {

    public static class Cashflow {
        public double income;
        public double expense;
        public double net;

        public Cashflow(double income, double expense, double net) {
            this.income = income;
            this.expense = expense;
            this.net = net;
        }
    }

    public static Cashflow calculateCashflow(List<Transaction> transactions, String startDate, String endDate) {
        double income = 0;
        double expense = 0;

        for (Transaction t : transactions) {
            if (startDate != null && t.getDate().compareTo(startDate) < 0) continue;
            if (endDate != null && t.getDate().compareTo(endDate) > 0) continue;

            if ("income".equals(t.getType())) {
                income += t.getAmount();
            } else if ("expense".equals(t.getType())) {
                expense += t.getAmount();
            }
            // "transfer" is excluded from cashflow and category distributions
        }

        return new Cashflow(income, expense, income - expense);
    }

    public static List<CategoryExpense> calculateCategoryExpenses(List<Transaction> transactions, List<Category> categories, String startDate, String endDate) {
        Map<String, Category> catMap = new HashMap<>();
        for (Category c : categories) {
            catMap.put(c.getId(), c);
        }

        Map<String, Double> sums = new HashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        double totalExpense = 0;

        for (Transaction t : transactions) {
            if (!"expense".equals(t.getType())) continue;
            if (startDate != null && t.getDate().compareTo(startDate) < 0) continue;
            if (endDate != null && t.getDate().compareTo(endDate) > 0) continue;

            double current = sums.containsKey(t.getCategoryId()) ? sums.get(t.getCategoryId()) : 0;
            sums.put(t.getCategoryId(), current + t.getAmount());

            int count = counts.containsKey(t.getCategoryId()) ? counts.get(t.getCategoryId()) : 0;
            counts.put(t.getCategoryId(), count + 1);

            totalExpense += t.getAmount();
        }

        List<CategoryExpense> result = new ArrayList<>();
        for (Map.Entry<String, Double> entry : sums.entrySet()) {
            String catId = entry.getKey();
            double amt = entry.getValue();
            int count = counts.get(catId);

            Category cat = catMap.get(catId);
            String name = cat != null ? cat.getName() : "Lainnya";
            String icon = cat != null ? cat.getIcon() : "Tag";
            String color = cat != null ? cat.getColor() : "#64748B";

            double pct = totalExpense > 0 ? (amt / totalExpense) * 100.0 : 0;
            result.add(new CategoryExpense(catId, name, icon, color, amt, Math.round(pct * 10.0) / 10.0, count));
        }

        Collections.sort(result, new Comparator<CategoryExpense>() {
            @Override
            public int compare(CategoryExpense o1, CategoryExpense o2) {
                return Double.compare(o2.getAmount(), o1.getAmount());
            }
        });

        return result;
    }

    public static List<BudgetAnalysis> analyzeBudgets(List<Budget> budgets, List<Category> categories, List<Transaction> transactions, String targetMonth) {
        Map<String, Category> catMap = new HashMap<>();
        for (Category c : categories) catMap.put(c.getId(), c);

        Map<String, Double> spentMap = new HashMap<>();
        for (Transaction t : transactions) {
            if ("expense".equals(t.getType()) && t.getDate().startsWith(targetMonth)) {
                double curr = spentMap.containsKey(t.getCategoryId()) ? spentMap.get(t.getCategoryId()) : 0;
                spentMap.put(t.getCategoryId(), curr + t.getAmount());
            }
        }

        List<BudgetAnalysis> result = new ArrayList<>();
        for (Budget b : budgets) {
            Category cat = catMap.get(b.getCategoryId());
            if (cat == null) {
                cat = new Category(b.getCategoryId(), "Kategori", "expense", "Tag", "#64748B");
            }
            double spent = spentMap.containsKey(b.getCategoryId()) ? spentMap.get(b.getCategoryId()) : 0;
            double limit = b.getMonthlyLimit();
            int pct = 0;
            if (limit > 0) {
                pct = (int) ((spent / limit) * 100.0);
            }
            double remaining = Math.max(0, limit - spent);

            String status = "aman";
            if (limit <= 0) {
                status = spent > 0 ? "overbudget" : "aman";
            } else if (pct > 100) {
                status = "overbudget";
            } else if (pct == 100) {
                status = "batas";
            } else {
                status = "aman";
            }

            result.add(new BudgetAnalysis(b, cat, spent, remaining, pct, status));
        }

        return result;
    }
}
