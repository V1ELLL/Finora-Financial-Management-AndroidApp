package com.finora.financialmanagement.models;

public class CategoryExpense {
    private String categoryId;
    private String name;
    private String icon;
    private String color;
    private double amount;
    private double percentage;
    private int count;

    public CategoryExpense(String categoryId, String name, String icon, String color, double amount, double percentage, int count) {
        this.categoryId = categoryId;
        this.name = name;
        this.icon = icon;
        this.color = color;
        this.amount = amount;
        this.percentage = percentage;
        this.count = count;
    }

    public String getCategoryId() { return categoryId; }
    public String getName() { return name; }
    public String getIcon() { return icon; }
    public String getColor() { return color; }
    public double getAmount() { return amount; }
    public double getPercentage() { return percentage; }
    public int getCount() { return count; }
}