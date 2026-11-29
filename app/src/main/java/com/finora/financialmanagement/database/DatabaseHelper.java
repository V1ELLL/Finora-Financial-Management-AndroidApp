package com.finora.financialmanagement.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.finora.financialmanagement.models.Budget;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.SavingsGoal;
import com.finora.financialmanagement.models.SavingsLog;
import com.finora.financialmanagement.models.Transaction;
import com.finora.financialmanagement.models.UserProfile;
import com.finora.financialmanagement.models.Wallet;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "finora.db";
    private static final int DATABASE_VERSION = 4;

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Transactions
        db.execSQL("CREATE TABLE transactions (" +
                "id TEXT PRIMARY KEY, " +
                "type TEXT, " +
                "amount REAL, " +
                "category_id TEXT, " +
                "wallet_id TEXT, " +
                "target_wallet_id TEXT, " +
                "date TEXT, " +
                "time TEXT, " +
                "note TEXT, " +
                "created_at INTEGER)");

        // Categories
        db.execSQL("CREATE TABLE categories (" +
                "id TEXT PRIMARY KEY, " +
                "name TEXT, " +
                "type TEXT, " +
                "icon TEXT, " +
                "color TEXT, " +
                "is_custom INTEGER DEFAULT 0)");

        // Wallets
        db.execSQL("CREATE TABLE wallets (" +
                "id TEXT PRIMARY KEY, " +
                "name TEXT, " +
                "type TEXT, " +
                "balance REAL, " +
                "icon TEXT, " +
                "color TEXT, " +
                "account_number TEXT)");

        // Budgets
        db.execSQL("CREATE TABLE budgets (" +
                "id TEXT PRIMARY KEY, " +
                "category_id TEXT, " +
                "monthly_limit REAL, " +
                "month TEXT)");

        // Savings Goals
        db.execSQL("CREATE TABLE savings_goals (" +
                "id TEXT PRIMARY KEY, " +
                "title TEXT, " +
                "target_amount REAL, " +
                "current_amount REAL, " +
                "deadline TEXT, " +
                "icon TEXT, " +
                "color TEXT)");

        // Savings Logs
        db.execSQL("CREATE TABLE savings_logs (" +
                "id TEXT PRIMARY KEY, " +
                "goal_id TEXT, " +
                "amount REAL, " +
                "date TEXT, " +
                "type TEXT, " +
                "note TEXT)");

        // Profile
        db.execSQL("CREATE TABLE profile (" +
                "id INTEGER PRIMARY KEY, " +
                "name TEXT, " +
                "hide_balance INTEGER, " +
                "pin_code TEXT, " +
                "pin_enabled INTEGER, " +
                "biometric_enabled INTEGER, " +
                "last_pin_update TEXT, " +
                "theme TEXT)");

        seedDefaults(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // --- Migration v1 → v2: Remove all seed/dummy data, recalculate wallet balances ---

            // 1. Delete known seed transactions
            String[] seedTxIds = {"tx_1", "tx_2", "tx_3", "tx_4", "tx_5", "tx_6", "tx_7"};
            for (String txId : seedTxIds) {
                // We must NOT use deleteTransaction() here because that would
                // revert wallet balances from a state that was already inconsistent.
                // Just delete the row directly.
                db.delete("transactions", "id = ?", new String[]{txId});
            }

            // 2. Delete known seed budgets
            String[] seedBudgetIds = {"b_food", "b_transport", "b_shopping", "b_bills"};
            for (String id : seedBudgetIds) {
                db.delete("budgets", "id = ?", new String[]{id});
            }

            // 3. Delete known seed savings goals and logs
            String[] seedGoalIds = {"sg_emergency", "sg_vacation"};
            for (String id : seedGoalIds) {
                db.delete("savings_logs", "goal_id = ?", new String[]{id});
                db.delete("savings_goals", "id = ?", new String[]{id});
            }

            // 4. Recalculate each wallet balance purely from remaining transactions
            // First, reset all wallet balances to zero
            db.execSQL("UPDATE wallets SET balance = 0");

            // Then, for each remaining transaction, apply its effect
            Cursor txCursor = db.rawQuery("SELECT type, amount, wallet_id FROM transactions", null);
            if (txCursor.moveToFirst()) {
                do {
                    String type = txCursor.getString(0);
                    double amount = txCursor.getDouble(1);
                    String walletId = txCursor.getString(2);
                    double delta = "income".equals(type) ? amount : -amount;
                    db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?",
                            new Object[]{delta, walletId});
                } while (txCursor.moveToNext());
            }
            txCursor.close();

            // 5. If there are no wallets at all (shouldn't happen), insert a default one
            Cursor wc = db.rawQuery("SELECT COUNT(*) FROM wallets", null);
            int walletCount = 0;
            if (wc.moveToFirst()) walletCount = wc.getInt(0);
            wc.close();
            if (walletCount == 0) {
                ContentValues cv = new ContentValues();
                cv.put("id", "w_default");
                cv.put("name", "Dompet Utama");
                cv.put("type", "cash");
                cv.put("balance", 0);
                cv.put("icon", "Wallet");
                cv.put("color", "#2563EB");
                cv.put("account_number", "");
                db.insert("wallets", null, cv);
            }

            // 6. Ensure a profile row exists
            Cursor pc = db.rawQuery("SELECT COUNT(*) FROM profile", null);
            int profileCount = 0;
            if (pc.moveToFirst()) profileCount = pc.getInt(0);
            pc.close();
            if (profileCount == 0) {
                ContentValues pVal = new ContentValues();
                pVal.put("id", 1);
                pVal.put("name", "Pengguna Finora");
                pVal.put("hide_balance", 0);
                pVal.put("pin_code", "123456");
                pVal.put("pin_enabled", 0);
                pVal.put("biometric_enabled", 0);
                pVal.put("last_pin_update", "");
                pVal.put("theme", "light");
                db.insert("profile", null, pVal);
            }
        }

        if (oldVersion < 3) {
            // --- Migration v2 → v3: Add is_custom column, expand categories, rename wallets ---

            // 1. Add is_custom column to categories (safe if already exists)
            try {
                db.execSQL("ALTER TABLE categories ADD COLUMN is_custom INTEGER DEFAULT 0");
            } catch (Exception ignored) {
            }

            // 2. Rename existing categories
            db.execSQL("UPDATE categories SET name = 'Belanja' WHERE id = 'cat_shopping'");
            db.execSQL("UPDATE categories SET name = 'Tagihan & Utilitas' WHERE id = 'cat_bills'");
            db.execSQL("UPDATE categories SET name = 'Hiburan' WHERE id = 'cat_entertainment'");
            db.execSQL("UPDATE categories SET name = 'Kesehatan' WHERE id = 'cat_health'");
            db.execSQL("UPDATE categories SET name = 'Gaji' WHERE id = 'cat_salary'");
            db.execSQL("UPDATE categories SET name = 'Freelance' WHERE id = 'cat_freelance'");
            db.execSQL("UPDATE categories SET name = 'Investasi' WHERE id = 'cat_invest'");

            // 3. Insert new expense categories
            insertCategoryIfNotExists(db, "cat_pulsa", "Pulsa & Internet", "expense", "Smartphone", "#6366F1");
            insertCategoryIfNotExists(db, "cat_home", "Rumah Tangga", "expense", "Home", "#78716C");
            insertCategoryIfNotExists(db, "cat_fashion", "Pakaian & Aksesoris", "expense", "Shirt", "#F43F5E");
            insertCategoryIfNotExists(db, "cat_selfcare", "Perawatan Diri", "expense", "Sparkles", "#E879F9");
            insertCategoryIfNotExists(db, "cat_social", "Sosial & Donasi", "expense", "Heart", "#F97316");
            insertCategoryIfNotExists(db, "cat_subscription", "Langganan", "expense", "CreditCard", "#0EA5E9");
            insertCategoryIfNotExists(db, "cat_travel", "Perjalanan", "expense", "Plane", "#14B8A6");

            // 4. Insert new income categories
            insertCategoryIfNotExists(db, "cat_allowance", "Uang Saku", "income", "Wallet", "#F59E0B");
            insertCategoryIfNotExists(db, "cat_gift", "Hadiah", "income", "Gift", "#EC4899");
            insertCategoryIfNotExists(db, "cat_business", "Usaha", "income", "Store", "#7C3AED");
            insertCategoryIfNotExists(db, "cat_selling", "Penjualan", "income", "Tag", "#0EA5E9");
            insertCategoryIfNotExists(db, "cat_cashback", "Cashback & Reward", "income", "ArrowDownCircle", "#10B981");

            // 5. Update other_inc icon
            db.execSQL("UPDATE categories SET icon = 'PlusCircle' WHERE id = 'cat_other_inc'");

            // 6. Update wallet names
            db.execSQL("UPDATE wallets SET name = 'Bank', color = '#2563EB' WHERE type = 'bank' AND (name = 'BCA Utama' OR name LIKE '%Bank%')");
            db.execSQL("UPDATE wallets SET name = 'E-Wallet', color = '#0073AE' WHERE type = 'ewallet' AND (name = 'GoPay / E-Wallet' OR name LIKE '%GoPay%' OR name LIKE '%E-Wallet%')");
            db.execSQL("UPDATE wallets SET name = 'Tunai', color = '#16A34A' WHERE type = 'cash' AND (name = 'Kas Tunai' OR name = 'Dompet Utama')");
        }

        if (oldVersion < 4) {
            // --- Migration v3 → v4: Add target_wallet_id column for atomic transfer feature ---
            try {
                db.execSQL("ALTER TABLE transactions ADD COLUMN target_wallet_id TEXT");
            } catch (Exception ignored) {
            }
        }
    }

    private void seedDefaults(SQLiteDatabase db) {
        // Expense categories (15)
        insertCategoryInternal(db, "cat_food", "Makanan & Minuman", "expense", "Utensils", "#DC2626");
        insertCategoryInternal(db, "cat_transport", "Transportasi", "expense", "Car", "#2563EB");
        insertCategoryInternal(db, "cat_shopping", "Belanja", "expense", "ShoppingBag", "#7C3AED");
        insertCategoryInternal(db, "cat_bills", "Tagihan & Utilitas", "expense", "Zap", "#D97706");
        insertCategoryInternal(db, "cat_entertainment", "Hiburan", "expense", "Film", "#EC4899");
        insertCategoryInternal(db, "cat_health", "Kesehatan", "expense", "HeartPulse", "#059669");
        insertCategoryInternal(db, "cat_education", "Pendidikan", "expense", "GraduationCap", "#0284C7");
        insertCategoryInternal(db, "cat_pulsa", "Pulsa & Internet", "expense", "Smartphone", "#6366F1");
        insertCategoryInternal(db, "cat_home", "Rumah Tangga", "expense", "Home", "#78716C");
        insertCategoryInternal(db, "cat_fashion", "Pakaian & Aksesoris", "expense", "Shirt", "#F43F5E");
        insertCategoryInternal(db, "cat_selfcare", "Perawatan Diri", "expense", "Sparkles", "#E879F9");
        insertCategoryInternal(db, "cat_social", "Sosial & Donasi", "expense", "Heart", "#F97316");
        insertCategoryInternal(db, "cat_subscription", "Langganan", "expense", "CreditCard", "#0EA5E9");
        insertCategoryInternal(db, "cat_travel", "Perjalanan", "expense", "Plane", "#14B8A6");
        insertCategoryInternal(db, "cat_other_exp", "Pengeluaran Lain", "expense", "MoreHorizontal", "#64748B");

        // Income categories (10)
        insertCategoryInternal(db, "cat_salary", "Gaji", "income", "Briefcase", "#16A34A");
        insertCategoryInternal(db, "cat_freelance", "Freelance", "income", "Laptop", "#0D9488");
        insertCategoryInternal(db, "cat_invest", "Investasi", "income", "TrendingUp", "#2563EB");
        insertCategoryInternal(db, "cat_bonus", "Bonus & THR", "income", "Award", "#D97706");
        insertCategoryInternal(db, "cat_allowance", "Uang Saku", "income", "Wallet", "#F59E0B");
        insertCategoryInternal(db, "cat_gift", "Hadiah", "income", "Gift", "#EC4899");
        insertCategoryInternal(db, "cat_business", "Usaha", "income", "Store", "#7C3AED");
        insertCategoryInternal(db, "cat_selling", "Penjualan", "income", "Tag", "#0EA5E9");
        insertCategoryInternal(db, "cat_cashback", "Cashback & Reward", "income", "ArrowDownCircle", "#10B981");
        insertCategoryInternal(db, "cat_other_inc", "Pemasukan Lain", "income", "PlusCircle", "#8B5CF6");

        // One default wallet with zero balance
        insertWalletInternal(db, "w_default", "Tunai", "cash", 0, "Wallet", "#16A34A", "");

        // Default profile with neutral name
        ContentValues pVal = new ContentValues();
        pVal.put("id", 1);
        pVal.put("name", "Pengguna Finora");
        pVal.put("hide_balance", 0);
        pVal.put("pin_code", "123456");
        pVal.put("pin_enabled", 0);
        pVal.put("biometric_enabled", 0);
        pVal.put("last_pin_update", "");
        pVal.put("theme", "system");
        db.insert("profile", null, pVal);
    }

    private void insertCategoryInternal(SQLiteDatabase db, String id, String name, String type, String icon, String color) {
        insertCategoryInternal(db, id, name, type, icon, color, false);
    }

    private void insertCategoryInternal(SQLiteDatabase db, String id, String name, String type, String icon, String color, boolean isCustom) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("name", name);
        cv.put("type", type);
        cv.put("icon", icon);
        cv.put("color", color);
        cv.put("is_custom", isCustom ? 1 : 0);
        db.insert("categories", null, cv);
    }

    private void insertWalletInternal(SQLiteDatabase db, String id, String name, String type, double balance, String icon, String color, String acc) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("name", name);
        cv.put("type", type);
        cv.put("balance", balance);
        cv.put("icon", icon);
        cv.put("color", color);
        cv.put("account_number", acc);
        db.insert("wallets", null, cv);
    }

    private void insertBudgetInternal(SQLiteDatabase db, String id, String categoryId, double limit, String month) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("category_id", categoryId);
        cv.put("monthly_limit", limit);
        cv.put("month", month);
        db.insert("budgets", null, cv);
    }

    private void insertSavingsGoalInternal(SQLiteDatabase db, String id, String title, double target, double current, String deadline, String icon, String color) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("title", title);
        cv.put("target_amount", target);
        cv.put("current_amount", current);
        cv.put("deadline", deadline);
        cv.put("icon", icon);
        cv.put("color", color);
        db.insert("savings_goals", null, cv);
    }

    private void insertSavingsLogInternal(SQLiteDatabase db, String id, String goalId, double amount, String date, String type, String note) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("goal_id", goalId);
        cv.put("amount", amount);
        cv.put("date", date);
        cv.put("type", type);
        cv.put("note", note);
        db.insert("savings_logs", null, cv);
    }

    private void insertTransactionInternal(SQLiteDatabase db, String id, String type, double amount, String catId, String walletId, String targetWalletId, String date, String time, String note, long createdAt) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("type", type);
        cv.put("amount", amount);
        cv.put("category_id", catId);
        cv.put("wallet_id", walletId);
        cv.put("target_wallet_id", targetWalletId);
        cv.put("date", date);
        cv.put("time", time);
        cv.put("note", note);
        cv.put("created_at", createdAt);
        db.insert("transactions", null, cv);
    }

    private void insertTransactionInternal(SQLiteDatabase db, String id, String type, double amount, String catId, String walletId, String date, String time, String note, long createdAt) {
        insertTransactionInternal(db, id, type, amount, catId, walletId, null, date, time, note, createdAt);
    }

    // --- TRANSACTIONS ---

    public List<Transaction> getTransactions() {
        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM transactions ORDER BY date DESC, time DESC, created_at DESC", null);
        if (c.moveToFirst()) {
            do {
                int targetWIdx = c.getColumnIndex("target_wallet_id");
                String targetWId = (targetWIdx >= 0) ? c.getString(targetWIdx) : null;
                Transaction t = new Transaction(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("type")),
                        c.getDouble(c.getColumnIndexOrThrow("amount")),
                        c.getString(c.getColumnIndexOrThrow("category_id")),
                        c.getString(c.getColumnIndexOrThrow("wallet_id")),
                        targetWId,
                        c.getString(c.getColumnIndexOrThrow("date")),
                        c.getString(c.getColumnIndexOrThrow("time")),
                        c.getString(c.getColumnIndexOrThrow("note")),
                        c.getLong(c.getColumnIndexOrThrow("created_at"))
                );
                list.add(t);
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public Transaction getTransactionById(String id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM transactions WHERE id = ?", new String[]{id});
        Transaction t = null;
        if (c.moveToFirst()) {
            int targetWIdx = c.getColumnIndex("target_wallet_id");
            String targetWId = (targetWIdx >= 0) ? c.getString(targetWIdx) : null;
            t = new Transaction(
                    c.getString(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("type")),
                    c.getDouble(c.getColumnIndexOrThrow("amount")),
                    c.getString(c.getColumnIndexOrThrow("category_id")),
                    c.getString(c.getColumnIndexOrThrow("wallet_id")),
                    targetWId,
                    c.getString(c.getColumnIndexOrThrow("date")),
                    c.getString(c.getColumnIndexOrThrow("time")),
                    c.getString(c.getColumnIndexOrThrow("note")),
                    c.getLong(c.getColumnIndexOrThrow("created_at"))
            );
        }
        c.close();
        return t;
    }

    public boolean addTransaction(Transaction tx) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (tx.getId() == null || tx.getId().isEmpty()) {
                tx.setId("tx_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 1000));
            }
            if (tx.getCreatedAt() == 0) {
                tx.setCreatedAt(System.currentTimeMillis());
            }

            ContentValues cv = new ContentValues();
            cv.put("id", tx.getId());
            cv.put("type", tx.getType());
            cv.put("amount", tx.getAmount());
            cv.put("category_id", tx.getCategoryId());
            cv.put("wallet_id", tx.getWalletId());
            cv.put("target_wallet_id", tx.getTargetWalletId());
            cv.put("date", tx.getDate());
            cv.put("time", tx.getTime());
            cv.put("note", tx.getNote());
            cv.put("created_at", tx.getCreatedAt());

            db.insert("transactions", null, cv);

            // Update wallet balance atomically
            if ("transfer".equals(tx.getType())) {
                db.execSQL("UPDATE wallets SET balance = balance - ? WHERE id = ?", new Object[]{tx.getAmount(), tx.getWalletId()});
                db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{tx.getAmount(), tx.getTargetWalletId()});
            } else {
                double delta = "income".equals(tx.getType()) ? tx.getAmount() : -tx.getAmount();
                db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{delta, tx.getWalletId()});
            }

            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public boolean updateTransaction(Transaction updated) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Transaction oldTx = getTransactionById(updated.getId());
            if (oldTx == null) return false;

            // Revert old balance
            if ("transfer".equals(oldTx.getType())) {
                db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{oldTx.getAmount(), oldTx.getWalletId()});
                db.execSQL("UPDATE wallets SET balance = balance - ? WHERE id = ?", new Object[]{oldTx.getAmount(), oldTx.getTargetWalletId()});
            } else {
                double revertDelta = "income".equals(oldTx.getType()) ? -oldTx.getAmount() : oldTx.getAmount();
                db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{revertDelta, oldTx.getWalletId()});
            }

            // Update transaction record
            ContentValues cv = new ContentValues();
            cv.put("type", updated.getType());
            cv.put("amount", updated.getAmount());
            cv.put("category_id", updated.getCategoryId());
            cv.put("wallet_id", updated.getWalletId());
            cv.put("target_wallet_id", updated.getTargetWalletId());
            cv.put("date", updated.getDate());
            cv.put("time", updated.getTime());
            cv.put("note", updated.getNote());

            db.update("transactions", cv, "id = ?", new String[]{updated.getId()});

            // Apply new balance
            if ("transfer".equals(updated.getType())) {
                db.execSQL("UPDATE wallets SET balance = balance - ? WHERE id = ?", new Object[]{updated.getAmount(), updated.getWalletId()});
                db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{updated.getAmount(), updated.getTargetWalletId()});
            } else {
                double newDelta = "income".equals(updated.getType()) ? updated.getAmount() : -updated.getAmount();
                db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{newDelta, updated.getWalletId()});
            }

            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public boolean deleteTransaction(String id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Transaction oldTx = getTransactionById(id);
            if (oldTx == null) return false;

            if ("transfer".equals(oldTx.getType())) {
                db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{oldTx.getAmount(), oldTx.getWalletId()});
                db.execSQL("UPDATE wallets SET balance = balance - ? WHERE id = ?", new Object[]{oldTx.getAmount(), oldTx.getTargetWalletId()});
            } else {
                double revertDelta = "income".equals(oldTx.getType()) ? -oldTx.getAmount() : oldTx.getAmount();
                db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{revertDelta, oldTx.getWalletId()});
            }

            db.delete("transactions", "id = ?", new String[]{id});

            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    // --- CATEGORIES ---

    public List<Category> getCategories() {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM categories", null);
        if (c.moveToFirst()) {
            do {
                int isCustomIdx = c.getColumnIndex("is_custom");
                boolean isCustom = isCustomIdx >= 0 && c.getInt(isCustomIdx) == 1;
                list.add(new Category(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getString(c.getColumnIndexOrThrow("type")),
                        c.getString(c.getColumnIndexOrThrow("icon")),
                        c.getString(c.getColumnIndexOrThrow("color")),
                        isCustom
                ));
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public Category getCategoryById(String id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM categories WHERE id = ?", new String[]{id});
        Category cat = null;
        if (c.moveToFirst()) {
            int isCustomIdx = c.getColumnIndex("is_custom");
            boolean isCustom = isCustomIdx >= 0 && c.getInt(isCustomIdx) == 1;
            cat = new Category(
                    c.getString(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("name")),
                    c.getString(c.getColumnIndexOrThrow("type")),
                    c.getString(c.getColumnIndexOrThrow("icon")),
                    c.getString(c.getColumnIndexOrThrow("color")),
                    isCustom
            );
        }
        c.close();
        return cat;
    }

    public boolean addCategory(Category cat) {
        if (cat.getId() == null || cat.getId().isEmpty()) {
            cat.setId("cat_custom_" + System.currentTimeMillis());
        }
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("id", cat.getId());
        cv.put("name", cat.getName());
        cv.put("type", cat.getType());
        cv.put("icon", cat.getIcon());
        cv.put("color", cat.getColor());
        cv.put("is_custom", cat.isCustom() ? 1 : 0);
        return db.insert("categories", null, cv) != -1;
    }

    public boolean updateCategory(Category cat) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", cat.getName());
        cv.put("icon", cat.getIcon());
        cv.put("color", cat.getColor());
        cv.put("type", cat.getType());
        return db.update("categories", cv, "id = ?", new String[]{cat.getId()}) > 0;
    }

    public boolean deleteCategory(String categoryId) {
        if (isCategoryInUse(categoryId)) return false;
        SQLiteDatabase db = getWritableDatabase();
        return db.delete("categories", "id = ? AND is_custom = 1", new String[]{categoryId}) > 0;
    }

    public boolean isCategoryInUse(String categoryId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM transactions WHERE category_id = ?", new String[]{categoryId});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count > 0;
    }

    public boolean isCategoryInBudget(String categoryId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM budgets WHERE category_id = ?", new String[]{categoryId});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count > 0;
    }

    private void insertCategoryIfNotExists(SQLiteDatabase db, String id, String name, String type, String icon, String color) {
        Cursor c = db.rawQuery("SELECT id FROM categories WHERE id = ?", new String[]{id});
        if (!c.moveToFirst()) {
            ContentValues cv = new ContentValues();
            cv.put("id", id);
            cv.put("name", name);
            cv.put("type", type);
            cv.put("icon", icon);
            cv.put("color", color);
            cv.put("is_custom", 0);
            db.insert("categories", null, cv);
        }
        c.close();
    }

    // --- WALLETS ---

    public List<Wallet> getWallets() {
        List<Wallet> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM wallets", null);
        if (c.moveToFirst()) {
            do {
                list.add(new Wallet(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getString(c.getColumnIndexOrThrow("type")),
                        c.getDouble(c.getColumnIndexOrThrow("balance")),
                        c.getString(c.getColumnIndexOrThrow("icon")),
                        c.getString(c.getColumnIndexOrThrow("color")),
                        c.getString(c.getColumnIndexOrThrow("account_number"))
                ));
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public Wallet getWalletById(String id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM wallets WHERE id = ?", new String[]{id});
        Wallet w = null;
        if (c.moveToFirst()) {
            w = new Wallet(
                    c.getString(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("name")),
                    c.getString(c.getColumnIndexOrThrow("type")),
                    c.getDouble(c.getColumnIndexOrThrow("balance")),
                    c.getString(c.getColumnIndexOrThrow("icon")),
                    c.getString(c.getColumnIndexOrThrow("color")),
                    c.getString(c.getColumnIndexOrThrow("account_number"))
            );
        }
        c.close();
        return w;
    }

    public boolean addWallet(Wallet wallet) {
        if (wallet.getId() == null || wallet.getId().isEmpty()) {
            wallet.setId("w_" + System.currentTimeMillis());
        }
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("id", wallet.getId());
        cv.put("name", wallet.getName());
        cv.put("type", wallet.getType());
        cv.put("balance", wallet.getBalance());
        cv.put("icon", wallet.getIcon());
        cv.put("color", wallet.getColor());
        cv.put("account_number", wallet.getAccountNumber());
        return db.insert("wallets", null, cv) != -1;
    }

    public boolean transferFunds(String fromWalletId, String toWalletId, double amount, String note) {
        if (fromWalletId == null || toWalletId == null || fromWalletId.equals(toWalletId) || amount <= 0) return false;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Wallet from = getWalletById(fromWalletId);
            Wallet to = getWalletById(toWalletId);
            if (from == null || to == null) return false;
            if (from.getBalance() < amount) return false;

            db.execSQL("UPDATE wallets SET balance = balance - ? WHERE id = ?", new Object[]{amount, fromWalletId});
            db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{amount, toWalletId});

            SimpleDateFormat ymd = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.getDefault());
            String date = ymd.format(new Date());
            String time = hm.format(new Date());
            long now = System.currentTimeMillis();

            // Record single atomic transfer transaction
            insertTransactionInternal(db, "tx_tr_" + now, "transfer", amount, null, fromWalletId, toWalletId, date, time, note != null ? note : "", now);

            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    // --- BUDGETS ---

    public List<Budget> getBudgets(String month) {
        List<Budget> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM budgets WHERE month = ?", new String[]{month});
        if (c.moveToFirst()) {
            do {
                list.add(new Budget(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("category_id")),
                        c.getDouble(c.getColumnIndexOrThrow("monthly_limit")),
                        c.getString(c.getColumnIndexOrThrow("month"))
                ));
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public boolean upsertBudget(String categoryId, double limit, String month) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT id FROM budgets WHERE category_id = ? AND month = ?", new String[]{categoryId, month});
        ContentValues cv = new ContentValues();
        cv.put("category_id", categoryId);
        cv.put("monthly_limit", limit);
        cv.put("month", month);

        boolean ok;
        if (c.moveToFirst()) {
            String id = c.getString(0);
            ok = db.update("budgets", cv, "id = ?", new String[]{id}) > 0;
        } else {
            cv.put("id", "b_" + System.currentTimeMillis());
            ok = db.insert("budgets", null, cv) != -1;
        }
        c.close();
        return ok;
    }

    // --- SAVINGS GOALS ---

    public List<SavingsGoal> getSavingsGoals() {
        List<SavingsGoal> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM savings_goals", null);
        if (c.moveToFirst()) {
            do {
                SavingsGoal g = new SavingsGoal(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("title")),
                        c.getDouble(c.getColumnIndexOrThrow("target_amount")),
                        c.getDouble(c.getColumnIndexOrThrow("current_amount")),
                        c.getString(c.getColumnIndexOrThrow("deadline")),
                        c.getString(c.getColumnIndexOrThrow("icon")),
                        c.getString(c.getColumnIndexOrThrow("color"))
                );
                list.add(g);
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public boolean addSavingsGoal(SavingsGoal goal) {
        if (goal.getId() == null || goal.getId().isEmpty()) {
            goal.setId("sg_" + System.currentTimeMillis());
        }
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("id", goal.getId());
        cv.put("title", goal.getTitle());
        cv.put("target_amount", goal.getTargetAmount());
        cv.put("current_amount", goal.getCurrentAmount());
        cv.put("deadline", goal.getDeadline());
        cv.put("icon", goal.getIcon());
        cv.put("color", goal.getColor());
        return db.insert("savings_goals", null, cv) != -1;
    }

    public boolean depositToSavings(String goalId, double amount, String walletId, String note) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("UPDATE savings_goals SET current_amount = current_amount + ? WHERE id = ?", new Object[]{amount, goalId});
            db.execSQL("UPDATE wallets SET balance = balance - ? WHERE id = ?", new Object[]{amount, walletId});

            SimpleDateFormat ymd = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.getDefault());
            String date = ymd.format(new Date());
            String time = hm.format(new Date());
            long now = System.currentTimeMillis();

            insertSavingsLogInternal(db, "log_" + now, goalId, amount, date, "deposit", note != null ? note : "Setoran Tabungan");

            Cursor c = db.rawQuery("SELECT title FROM savings_goals WHERE id = ?", new String[]{goalId});
            String title = "Tabungan";
            if (c.moveToFirst()) title = c.getString(0);
            c.close();

            insertTransactionInternal(db, "tx_sav_dep_" + now, "expense", amount, "cat_other_exp", walletId, date, time, "Setor ke: " + title + (note != null && !note.isEmpty() ? " (" + note + ")" : ""), now);

            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public boolean withdrawFromSavings(String goalId, double amount, String walletId, String note) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("UPDATE savings_goals SET current_amount = MAX(0, current_amount - ?) WHERE id = ?", new Object[]{amount, goalId});
            db.execSQL("UPDATE wallets SET balance = balance + ? WHERE id = ?", new Object[]{amount, walletId});

            SimpleDateFormat ymd = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.getDefault());
            String date = ymd.format(new Date());
            String time = hm.format(new Date());
            long now = System.currentTimeMillis();

            insertSavingsLogInternal(db, "log_" + now, goalId, amount, date, "withdraw", note != null ? note : "Penarikan Tabungan");

            Cursor c = db.rawQuery("SELECT title FROM savings_goals WHERE id = ?", new String[]{goalId});
            String title = "Tabungan";
            if (c.moveToFirst()) title = c.getString(0);
            c.close();

            insertTransactionInternal(db, "tx_sav_wd_" + now, "income", amount, "cat_other_inc", walletId, date, time, "Tarik dari: " + title + (note != null && !note.isEmpty() ? " (" + note + ")" : ""), now);

            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    // --- PROFILE ---

    public UserProfile getProfile() {
        UserProfile p = new UserProfile();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM profile WHERE id = 1", null);
        if (c.moveToFirst()) {
            p.setName(c.getString(c.getColumnIndexOrThrow("name")));
            p.setHideBalance(c.getInt(c.getColumnIndexOrThrow("hide_balance")) == 1);
            p.setPinCode(c.getString(c.getColumnIndexOrThrow("pin_code")));
            p.setPinEnabled(c.getInt(c.getColumnIndexOrThrow("pin_enabled")) == 1);
            p.setBiometricEnabled(c.getInt(c.getColumnIndexOrThrow("biometric_enabled")) == 1);
            p.setLastPinUpdate(c.getString(c.getColumnIndexOrThrow("last_pin_update")));
            p.setTheme(c.getString(c.getColumnIndexOrThrow("theme")));
        }
        c.close();
        return p;
    }

    public boolean updateProfile(UserProfile p) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", p.getName());
        cv.put("hide_balance", p.isHideBalance() ? 1 : 0);
        cv.put("pin_code", p.getPinCode());
        cv.put("pin_enabled", p.isPinEnabled() ? 1 : 0);
        cv.put("biometric_enabled", p.isBiometricEnabled() ? 1 : 0);
        cv.put("last_pin_update", p.getLastPinUpdate());
        cv.put("theme", p.getTheme());
        return db.update("profile", cv, "id = 1", null) > 0;
    }

    // --- BACKUP & RESTORE & CSV ---

    public String exportBackupJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("version", "1.0");
            root.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(new Date()));
            root.put("appName", "Finora");

            // Transactions
            JSONArray txArr = new JSONArray();
            for (Transaction t : getTransactions()) {
                JSONObject o = new JSONObject();
                o.put("id", t.getId());
                o.put("type", t.getType());
                o.put("amount", t.getAmount());
                o.put("categoryId", t.getCategoryId());
                o.put("walletId", t.getWalletId());
                o.put("targetWalletId", t.getTargetWalletId());
                o.put("date", t.getDate());
                o.put("time", t.getTime());
                o.put("note", t.getNote());
                o.put("createdAt", t.getCreatedAt());
                txArr.put(o);
            }
            root.put("transactions", txArr);

            // Wallets
            JSONArray wArr = new JSONArray();
            for (Wallet w : getWallets()) {
                JSONObject o = new JSONObject();
                o.put("id", w.getId());
                o.put("name", w.getName());
                o.put("type", w.getType());
                o.put("balance", w.getBalance());
                o.put("icon", w.getIcon());
                o.put("color", w.getColor());
                o.put("accountNumber", w.getAccountNumber());
                wArr.put(o);
            }
            root.put("wallets", wArr);

            return root.toString(2);
        } catch (Exception e) {
            return "{}";
        }
    }

    public String exportTransactionsToCSV() {
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Tanggal,Waktu,Tipe,Kategori,Dompet,Nominal (Rp),Catatan\n");

        List<Transaction> txList = getTransactions();
        List<Category> catList = getCategories();
        List<Wallet> wList = getWallets();

        java.util.Map<String, String> catMap = new java.util.HashMap<>();
        for (Category c : catList) catMap.put(c.getId(), c.getName());

        java.util.Map<String, String> wMap = new java.util.HashMap<>();
        for (Wallet w : wList) wMap.put(w.getId(), w.getName());

        for (Transaction t : txList) {
            String catName = "Transfer";
            if (!"transfer".equals(t.getType())) {
                catName = catMap.containsKey(t.getCategoryId()) ? catMap.get(t.getCategoryId()) : "Lainnya";
            }
            String wName = wMap.containsKey(t.getWalletId()) ? wMap.get(t.getWalletId()) : "Utama";
            if ("transfer".equals(t.getType()) && t.getTargetWalletId() != null) {
                String toName = wMap.containsKey(t.getTargetWalletId()) ? wMap.get(t.getTargetWalletId()) : "Tujuan";
                wName = wName + " -> " + toName;
            }
            String note = t.getNote() != null ? t.getNote().replace("\"", "\"\"") : "";

            String typeLabel = "expense".equals(t.getType()) ? "Pengeluaran" : ("transfer".equals(t.getType()) ? "Transfer" : "Pemasukan");

            sb.append(t.getId()).append(",")
                    .append(t.getDate()).append(",")
                    .append(t.getTime() != null ? t.getTime() : "").append(",")
                    .append(typeLabel).append(",")
                    .append("\"").append(catName).append("\",")
                    .append("\"").append(wName).append("\",")
                    .append((long) t.getAmount()).append(",")
                    .append("\"").append(note).append("\"\n");
        }
        return sb.toString();
    }

    public void resetToDefault() {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("DELETE FROM transactions");
        db.execSQL("DELETE FROM budgets");
        db.execSQL("DELETE FROM savings_logs");
        db.execSQL("DELETE FROM savings_goals");
        db.execSQL("DELETE FROM wallets");
        db.execSQL("DELETE FROM categories");
        db.execSQL("DELETE FROM profile");
        seedDefaults(db);
    }
}
