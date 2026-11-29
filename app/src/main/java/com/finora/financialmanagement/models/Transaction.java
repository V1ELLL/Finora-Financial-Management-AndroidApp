package com.finora.financialmanagement.models;

public class Transaction {
    private String id;
    private String type; // "income", "expense", or "transfer"
    private double amount;
    private String categoryId;
    private String walletId; // Source wallet
    private String targetWalletId; // Destination wallet for transfer
    private String date; // YYYY-MM-DD
    private String time; // HH:mm
    private String note;
    private long createdAt;

    public Transaction() {}

    public Transaction(String id, String type, double amount, String categoryId, String walletId, String date, String time, String note, long createdAt) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.categoryId = categoryId;
        this.walletId = walletId;
        this.targetWalletId = null;
        this.date = date;
        this.time = time;
        this.note = note;
        this.createdAt = createdAt;
    }

    public Transaction(String id, String type, double amount, String categoryId, String walletId, String targetWalletId, String date, String time, String note, long createdAt) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.categoryId = categoryId;
        this.walletId = walletId;
        this.targetWalletId = targetWalletId;
        this.date = date;
        this.time = time;
        this.note = note;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }

    public String getWalletId() { return walletId; }
    public void setWalletId(String walletId) { this.walletId = walletId; }

    public String getTargetWalletId() { return targetWalletId; }
    public void setTargetWalletId(String targetWalletId) { this.targetWalletId = targetWalletId; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
