package com.finora.financialmanagement.models;

public class UserProfile {
    private String name = "Pengguna Finora";
    private boolean hideBalance = false;
    private String pinCode = "123456";
    private boolean pinEnabled = false;
    private boolean biometricEnabled = false;
    private String lastPinUpdate = "";
    private String theme = "system";

    public UserProfile() {}

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean isHideBalance() { return hideBalance; }
    public void setHideBalance(boolean hideBalance) { this.hideBalance = hideBalance; }

    public String getPinCode() { return pinCode; }
    public void setPinCode(String pinCode) { this.pinCode = pinCode; }

    public boolean isPinEnabled() { return pinEnabled; }
    public void setPinEnabled(boolean pinEnabled) { this.pinEnabled = pinEnabled; }

    public boolean isBiometricEnabled() { return biometricEnabled; }
    public void setBiometricEnabled(boolean biometricEnabled) { this.biometricEnabled = biometricEnabled; }

    public String getLastPinUpdate() { return lastPinUpdate; }
    public void setLastPinUpdate(String lastPinUpdate) { this.lastPinUpdate = lastPinUpdate; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }
}
