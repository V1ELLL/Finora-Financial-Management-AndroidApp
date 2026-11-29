package com.finora.financialmanagement.models;

public class Budget {
    private String id;
    private String categoryId;
    private double monthlyLimit;
    private String month; // YYYY-MM

    public Budget() {}

    public Budget(String id, String categoryId, double monthlyLimit, String month) {
        this.id = id;
        this.categoryId = categoryId;
        this.monthlyLimit = monthlyLimit;
        this.month = month;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }

    public double getMonthlyLimit() { return monthlyLimit; }
    public void setMonthlyLimit(double monthlyLimit) { this.monthlyLimit = monthlyLimit; }

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }
}