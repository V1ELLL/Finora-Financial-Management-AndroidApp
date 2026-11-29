package com.finora.financialmanagement.models;

public class SavingsLog {
    private String id;
    private String goalId;
    private double amount;
    private String date;
    private String type; // "deposit" or "withdraw"
    private String note;

    public SavingsLog() {}

    public SavingsLog(String id, String goalId, double amount, String date, String type, String note) {
        this.id = id;
        this.goalId = goalId;
        this.amount = amount;
        this.date = date;
        this.type = type;
        this.note = note;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getGoalId() { return goalId; }
    public void setGoalId(String goalId) { this.goalId = goalId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}