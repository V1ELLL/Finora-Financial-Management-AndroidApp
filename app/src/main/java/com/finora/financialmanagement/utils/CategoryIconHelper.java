package com.finora.financialmanagement.utils;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.models.Category;

public class CategoryIconHelper {

    public static int getCategoryIconRes(Category cat, String catId, String type) {
        if ("transfer".equalsIgnoreCase(type)) {
            return R.drawable.ic_transfer;
        }

        if (cat != null && cat.getIcon() != null && !cat.getIcon().isEmpty()) {
            int res = getIconResByName(cat.getIcon());
            if (res != 0) return res;
        }

        if (catId != null) {
            int res = getIconResByCatId(catId);
            if (res != 0) return res;
        }

        return "income".equalsIgnoreCase(type) ? R.drawable.ic_trending_up : R.drawable.ic_trending_down;
    }

    public static int getCategoryIconRes(Category cat, String catId, boolean isIncome) {
        return getCategoryIconRes(cat, catId, isIncome ? "income" : "expense");
    }

    public static int getIconResByName(String iconName) {
        if (iconName == null) return 0;
        switch (iconName) {
            case "Utensils": return R.drawable.ic_cat_food;
            case "Car": return R.drawable.ic_cat_transport;
            case "ShoppingBag": return R.drawable.ic_cat_shopping;
            case "Zap": return R.drawable.ic_cat_bills;
            case "Film": return R.drawable.ic_cat_entertainment;
            case "HeartPulse": return R.drawable.ic_cat_health;
            case "GraduationCap": return R.drawable.ic_cat_education;
            case "Smartphone": return R.drawable.ic_cat_pulsa;
            case "Home": return R.drawable.ic_cat_home;
            case "Shirt": return R.drawable.ic_cat_fashion;
            case "Sparkles": return R.drawable.ic_cat_selfcare;
            case "Heart": return R.drawable.ic_cat_social;
            case "CreditCard": return R.drawable.ic_cat_subscription;
            case "Plane": return R.drawable.ic_cat_travel;
            case "Briefcase": return R.drawable.ic_cat_salary;
            case "Laptop": return R.drawable.ic_cat_freelance;
            case "TrendingUp": return R.drawable.ic_cat_invest;
            case "Award": return R.drawable.ic_cat_bonus;
            case "Wallet": return R.drawable.ic_cat_allowance;
            case "Gift": return R.drawable.ic_cat_gift;
            case "Store": return R.drawable.ic_cat_business;
            case "Tag": return R.drawable.ic_cat_selling;
            case "ArrowDownCircle": return R.drawable.ic_cat_cashback;
            case "PlusCircle":
            case "MoreHorizontal": return R.drawable.ic_cat_other;
            default: return 0;
        }
    }

    public static int getIconResByCatId(String catId) {
        if (catId == null) return 0;
        switch (catId) {
            case "cat_food": return R.drawable.ic_cat_food;
            case "cat_transport": return R.drawable.ic_cat_transport;
            case "cat_shopping": return R.drawable.ic_cat_shopping;
            case "cat_bills": return R.drawable.ic_cat_bills;
            case "cat_entertainment": return R.drawable.ic_cat_entertainment;
            case "cat_health": return R.drawable.ic_cat_health;
            case "cat_education": return R.drawable.ic_cat_education;
            case "cat_pulsa": return R.drawable.ic_cat_pulsa;
            case "cat_home": return R.drawable.ic_cat_home;
            case "cat_fashion": return R.drawable.ic_cat_fashion;
            case "cat_selfcare": return R.drawable.ic_cat_selfcare;
            case "cat_social": return R.drawable.ic_cat_social;
            case "cat_subscription": return R.drawable.ic_cat_subscription;
            case "cat_travel": return R.drawable.ic_cat_travel;
            case "cat_salary": return R.drawable.ic_cat_salary;
            case "cat_freelance": return R.drawable.ic_cat_freelance;
            case "cat_invest": return R.drawable.ic_cat_invest;
            case "cat_bonus": return R.drawable.ic_cat_bonus;
            case "cat_allowance": return R.drawable.ic_cat_allowance;
            case "cat_gift": return R.drawable.ic_cat_gift;
            case "cat_business": return R.drawable.ic_cat_business;
            case "cat_selling": return R.drawable.ic_cat_selling;
            case "cat_cashback": return R.drawable.ic_cat_cashback;
            case "cat_other_exp":
            case "cat_other_inc": return R.drawable.ic_cat_other;
            default: return 0;
        }
    }

    public static int getWalletIconRes(String walletType) {
        if ("bank".equalsIgnoreCase(walletType)) {
            return R.drawable.ic_bank;
        } else if ("ewallet".equalsIgnoreCase(walletType)) {
            return R.drawable.ic_phone;
        } else {
            return R.drawable.ic_wallet;
        }
    }
}
