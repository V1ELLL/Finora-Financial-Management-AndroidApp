package com.finora.financialmanagement.models;

import java.util.ArrayList;
import java.util.List;

public class SavingsGoal {
    private String id;
    private String title;
    private double targetAmount;
    private double currentAmount;
    private String deadline; // YYYY-MM-DD
    private String icon;
    private String color;
    private List<SavingsLog> logs = new ArrayList<>();

    public SavingsGoal() {}

    public SavingsGoal(String id, String title, double targetAmount, double currentAmount, String deadline, String icon, String color) {
        this.id = id;
        this.title = title;
        this.targetAmount = targetAmount;
        this.currentAmount = currentAmount;
        this.deadline = deadline;
        this.icon = icon;
        this.color = color;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public double getTargetAmount() { return targetAmount; }
    public void setTargetAmount(double targetAmount) { this.targetAmount = targetAmount; }

    public double getCurrentAmount() { return currentAmount; }
    public void setCurrentAmount(double currentAmount) { this.currentAmount = currentAmount; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public List<SavingsLog> getLogs() { return logs; }
    public void setLogs(List<SavingsLog> logs) { this.logs = logs; }
}