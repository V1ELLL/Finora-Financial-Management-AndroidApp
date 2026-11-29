package com.finora.financialmanagement.models;

public class BudgetAnalysis {
    private Budget budget;
    private Category category;
    private double spent;
    private double remaining;
    private int percentage;
    private String status; // "aman", "perhatian", "overbudget"

    public BudgetAnalysis(Budget budget, Category category, double spent, double remaining, int percentage, String status) {
        this.budget = budget;
        this.category = category;
        this.spent = spent;
        this.remaining = remaining;
        this.percentage = percentage;
        this.status = status;
    }

    public Budget getBudget() { return budget; }
    public Category getCategory() { return category; }
    public double getSpent() { return spent; }
    public double getRemaining() { return remaining; }
    public int getPercentage() { return percentage; }
    public String getStatus() { return status; }
}