package com.finora.financialmanagement.models;

public class Wallet {
    private String id;
    private String name;
    private String type; // "cash", "bank", "ewallet"
    private double balance;
    private String icon;
    private String color;
    private String accountNumber;

    public Wallet() {}

    public Wallet(String id, String name, String type, double balance, String icon, String color, String accountNumber) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.balance = balance;
        this.icon = icon;
        this.color = color;
        this.accountNumber = accountNumber;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
}