package com.finora.financialmanagement.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.fragment.app.Fragment;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.database.DatabaseHelper;
import com.finora.financialmanagement.fragments.BerandaFragment;
import com.finora.financialmanagement.fragments.ProfilFragment;
import com.finora.financialmanagement.fragments.StatistikFragment;
import com.finora.financialmanagement.fragments.TransaksiFragment;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.SavingsGoal;
import com.finora.financialmanagement.models.Transaction;
import com.finora.financialmanagement.models.UserProfile;
import com.finora.financialmanagement.models.Wallet;
import com.finora.financialmanagement.utils.CurrencyUtils;
import com.finora.financialmanagement.utils.DateUtils;
import com.finora.financialmanagement.utils.RupiahInputWatcher;
import com.finora.financialmanagement.utils.ThemeHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private BottomNavigationView bottomNav;
    private ExtendedFloatingActionButton fabAddTransaction;
    private DatabaseHelper db;
    private Fragment currentFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = DatabaseHelper.getInstance(this);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        bottomNav = findViewById(R.id.bottom_nav);
        fabAddTransaction = findViewById(R.id.fab_add_transaction);

        // Ensure FAB has safe clearance above BottomNavigationView dynamically
        bottomNav.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int navHeight = bottom - top;
            if (navHeight > 0) {
                ViewGroup.LayoutParams params = fabAddTransaction.getLayoutParams();
                if (params instanceof CoordinatorLayout.LayoutParams) {
                    CoordinatorLayout.LayoutParams lp = (CoordinatorLayout.LayoutParams) params;
                    int margin16dp = (int) (16 * getResources().getDisplayMetrics().density);
                    int targetBottomMargin = navHeight + margin16dp;
                    if (lp.bottomMargin != targetBottomMargin) {
                        lp.bottomMargin = targetBottomMargin;
                        fabAddTransaction.setLayoutParams(lp);
                    }
                }
            }
        });

        fabAddTransaction.setOnClickListener(v -> showTransactionDialog(null));

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_beranda) {
                switchFragment(new BerandaFragment(), "Finora", "Ringkasan Finansial Anda");
                return true;
            } else if (id == R.id.nav_transaksi) {
                switchFragment(new TransaksiFragment(), "Riwayat Transaksi", "Catatan Arus Keuangan");
                return true;
            } else if (id == R.id.nav_statistik) {
                switchFragment(new StatistikFragment(), "Laporan Finansial", "Analisis & Pola Belanja");
                return true;
            } else if (id == R.id.nav_profil) {
                switchFragment(new ProfilFragment(), "Profil & Keamanan", "Pengaturan Akun Lokal");
                return true;
            }
            return false;
        });

        // Initial fragment
        switchFragment(new BerandaFragment(), "Finora", "Ringkasan Finansial Anda");
    }

    public void switchFragment(Fragment fragment, String title, String subtitle) {
        currentFragment = fragment;
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
            getSupportActionBar().setSubtitle(subtitle);
        }
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    public void refreshCurrentFragment() {
        if (currentFragment instanceof BerandaFragment) {
            ((BerandaFragment) currentFragment).loadData();
        } else if (currentFragment instanceof TransaksiFragment) {
            ((TransaksiFragment) currentFragment).loadData();
        } else if (currentFragment instanceof StatistikFragment) {
            ((StatistikFragment) currentFragment).loadData();
        } else if (currentFragment instanceof ProfilFragment) {
            ((ProfilFragment) currentFragment).loadData();
        }
    }

    public void navigateToTab(int menuId) {
        bottomNav.setSelectedItemId(menuId);
    }

    // --- TRANSACTION DIALOG ---

    public void showTransactionDialog(Transaction txToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_transaction, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        TextView tvTitle = dialogView.findViewById(R.id.tv_dialog_title);
        TextView btnExpense = dialogView.findViewById(R.id.btn_type_expense);
        TextView btnIncome = dialogView.findViewById(R.id.btn_type_income);
        TextView btnTransfer = dialogView.findViewById(R.id.btn_type_transfer);
        EditText etAmount = dialogView.findViewById(R.id.et_amount);
        RupiahInputWatcher.attach(etAmount);

        TextView tvWalletLabel = dialogView.findViewById(R.id.tv_wallet_label);
        LinearLayout layoutCategorySection = dialogView.findViewById(R.id.layout_category_section);
        LinearLayout layoutTargetWalletSection = dialogView.findViewById(R.id.layout_target_wallet_section);

        Spinner spCategory = dialogView.findViewById(R.id.spinner_category);
        Spinner spWallet = dialogView.findViewById(R.id.spinner_wallet);
        Spinner spTargetWallet = dialogView.findViewById(R.id.spinner_target_wallet);

        EditText etDate = dialogView.findViewById(R.id.et_date);
        EditText etTime = dialogView.findViewById(R.id.et_time);
        EditText etNote = dialogView.findViewById(R.id.et_note);
        Button btnCancel = dialogView.findViewById(R.id.btn_cancel);
        Button btnDelete = dialogView.findViewById(R.id.btn_delete);
        Button btnSave = dialogView.findViewById(R.id.btn_save);

        final String[] selectedType = {txToEdit != null ? txToEdit.getType() : "expense"};

        List<Category> allCategories = db.getCategories();
        List<Wallet> allWallets = db.getWallets();

        // Wallet spinners
        List<String> walletNames = new ArrayList<>();
        int selectedWalletIndex = 0;
        int selectedTargetIndex = (allWallets.size() > 1) ? 1 : 0;
        for (int i = 0; i < allWallets.size(); i++) {
            Wallet w = allWallets.get(i);
            walletNames.add(w.getName() + " (" + CurrencyUtils.formatRupiah(w.getBalance()) + ")");
            if (txToEdit != null && w.getId().equals(txToEdit.getWalletId())) {
                selectedWalletIndex = i;
            }
            if (txToEdit != null && w.getId().equals(txToEdit.getTargetWalletId())) {
                selectedTargetIndex = i;
            }
        }
        ArrayAdapter<String> walletAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, walletNames);
        spWallet.setAdapter(walletAdapter);
        spWallet.setSelection(selectedWalletIndex);

        ArrayAdapter<String> targetWalletAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, walletNames);
        spTargetWallet.setAdapter(targetWalletAdapter);
        spTargetWallet.setSelection(selectedTargetIndex);

        // Helper to update category spinner based on type
        Runnable updateCategorySpinner = () -> {
            List<Category> filteredCats = new ArrayList<>();
            List<String> catNames = new ArrayList<>();
            int selCatIndex = 0;
            String targetType = "income".equals(selectedType[0]) ? "income" : "expense";
            for (Category c : allCategories) {
                if (targetType.equals(c.getType())) {
                    filteredCats.add(c);
                    catNames.add(c.getName());
                    if (txToEdit != null && c.getId().equals(txToEdit.getCategoryId())) {
                        selCatIndex = filteredCats.size() - 1;
                    }
                }
            }
            ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, catNames);
            spCategory.setAdapter(catAdapter);
            spCategory.setTag(filteredCats);
            spCategory.setSelection(selCatIndex);
        };

        Runnable updateTypeUI = () -> {
            if ("expense".equals(selectedType[0])) {
                btnExpense.setBackgroundResource(R.drawable.bg_segment_selected);
                btnExpense.setTextColor(getResources().getColor(R.color.expense_red));
                btnIncome.setBackgroundResource(0);
                btnIncome.setTextColor(getResources().getColor(R.color.text_tertiary));
                btnTransfer.setBackgroundResource(0);
                btnTransfer.setTextColor(getResources().getColor(R.color.text_tertiary));

                layoutCategorySection.setVisibility(View.VISIBLE);
                layoutTargetWalletSection.setVisibility(View.GONE);
                if (tvWalletLabel != null) tvWalletLabel.setText("Dompet / Akun");
                btnSave.setText(txToEdit != null ? "Simpan Perubahan" : "Simpan Transaksi");
                updateCategorySpinner.run();
            } else if ("income".equals(selectedType[0])) {
                btnIncome.setBackgroundResource(R.drawable.bg_segment_selected);
                btnIncome.setTextColor(getResources().getColor(R.color.income_green));
                btnExpense.setBackgroundResource(0);
                btnExpense.setTextColor(getResources().getColor(R.color.text_tertiary));
                btnTransfer.setBackgroundResource(0);
                btnTransfer.setTextColor(getResources().getColor(R.color.text_tertiary));

                layoutCategorySection.setVisibility(View.VISIBLE);
                layoutTargetWalletSection.setVisibility(View.GONE);
                if (tvWalletLabel != null) tvWalletLabel.setText("Dompet / Akun");
                btnSave.setText(txToEdit != null ? "Simpan Perubahan" : "Simpan Transaksi");
                updateCategorySpinner.run();
            } else { // "transfer"
                btnTransfer.setBackgroundResource(R.drawable.bg_segment_selected);
                btnTransfer.setTextColor(getResources().getColor(R.color.transfer_blue));
                btnExpense.setBackgroundResource(0);
                btnExpense.setTextColor(getResources().getColor(R.color.text_tertiary));
                btnIncome.setBackgroundResource(0);
                btnIncome.setTextColor(getResources().getColor(R.color.text_tertiary));

                layoutCategorySection.setVisibility(View.GONE);
                layoutTargetWalletSection.setVisibility(View.VISIBLE);
                if (tvWalletLabel != null) tvWalletLabel.setText("Dari (Sumber Dana)");
                btnSave.setText(txToEdit != null ? "Perbarui Transfer" : "Konfirmasi Transfer");
            }
        };

        btnExpense.setOnClickListener(v -> {
            selectedType[0] = "expense";
            updateTypeUI.run();
        });

        btnIncome.setOnClickListener(v -> {
            selectedType[0] = "income";
            updateTypeUI.run();
        });

        btnTransfer.setOnClickListener(v -> {
            selectedType[0] = "transfer";
            updateTypeUI.run();
        });

        updateTypeUI.run();

        // Default Date & Time
        Calendar cal = Calendar.getInstance();
        etDate.setText(txToEdit != null ? txToEdit.getDate() : DateUtils.getCurrentDate());
        etTime.setText(txToEdit != null && txToEdit.getTime() != null ? txToEdit.getTime() : DateUtils.getCurrentTime());

        etDate.setOnClickListener(v -> {
            DatePickerDialog dpd = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                String d = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth);
                etDate.setText(d);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            dpd.show();
        });

        etTime.setOnClickListener(v -> {
            TimePickerDialog tpd = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                String t = String.format("%02d:%02d", hourOfDay, minute);
                etTime.setText(t);
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true);
            tpd.show();
        });

        if (txToEdit != null) {
            tvTitle.setText("transfer".equals(txToEdit.getType()) ? "Edit Transfer" : "Edit Transaksi");
            etAmount.setText(RupiahInputWatcher.formatNumber((long) txToEdit.getAmount()));
            if (txToEdit.getNote() != null) etNote.setText(txToEdit.getNote());
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> {
                db.deleteTransaction(txToEdit.getId());
                Toast.makeText(this, "Transaksi berhasil dihapus", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                refreshCurrentFragment();
            });
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            long rawAmount = RupiahInputWatcher.getRawValue(etAmount);
            if (rawAmount <= 0) {
                Toast.makeText(this, "Nominal transaksi tidak boleh kosong", Toast.LENGTH_SHORT).show();
                return;
            }

            double amount = (double) rawAmount;
            String type = selectedType[0];
            String date = etDate.getText().toString().trim();
            String time = etTime.getText().toString().trim();
            String note = etNote.getText().toString().trim();

            if ("transfer".equals(type)) {
                if (allWallets.size() < 2) {
                    Toast.makeText(this, "Diperlukan minimal 2 dompet untuk transfer", Toast.LENGTH_SHORT).show();
                    return;
                }
                Wallet sourceWallet = allWallets.get(spWallet.getSelectedItemPosition());
                Wallet targetWallet = allWallets.get(spTargetWallet.getSelectedItemPosition());

                if (sourceWallet.getId().equals(targetWallet.getId())) {
                    Toast.makeText(this, "Dompet sumber dan tujuan tidak boleh sama", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Balance validation on source wallet
                double availableBalance = sourceWallet.getBalance();
                if (txToEdit != null && "transfer".equals(txToEdit.getType()) && sourceWallet.getId().equals(txToEdit.getWalletId())) {
                    availableBalance += txToEdit.getAmount();
                } else if (txToEdit != null && "expense".equals(txToEdit.getType()) && sourceWallet.getId().equals(txToEdit.getWalletId())) {
                    availableBalance += txToEdit.getAmount();
                } else if (txToEdit != null && "income".equals(txToEdit.getType()) && sourceWallet.getId().equals(txToEdit.getWalletId())) {
                    availableBalance -= txToEdit.getAmount();
                }

                if (availableBalance < amount) {
                    Toast.makeText(this, "Saldo " + sourceWallet.getName() + " tidak mencukupi untuk melakukan transfer.", Toast.LENGTH_LONG).show();
                    return;
                }

                if (txToEdit == null) {
                    Transaction newTx = new Transaction(null, "transfer", amount, null, sourceWallet.getId(), targetWallet.getId(), date, time, note, System.currentTimeMillis());
                    db.addTransaction(newTx);
                    Toast.makeText(this, "Transfer dana berhasil dicatat!", Toast.LENGTH_SHORT).show();
                } else {
                    txToEdit.setType("transfer");
                    txToEdit.setAmount(amount);
                    txToEdit.setCategoryId(null);
                    txToEdit.setWalletId(sourceWallet.getId());
                    txToEdit.setTargetWalletId(targetWallet.getId());
                    txToEdit.setDate(date);
                    txToEdit.setTime(time);
                    txToEdit.setNote(note);
                    db.updateTransaction(txToEdit);
                    Toast.makeText(this, "Transfer berhasil diperbarui!", Toast.LENGTH_SHORT).show();
                }
            } else {
                @SuppressWarnings("unchecked")
                List<Category> curCats = (List<Category>) spCategory.getTag();
                if (curCats == null || curCats.isEmpty()) {
                    Toast.makeText(this, "Kategori tidak valid", Toast.LENGTH_SHORT).show();
                    return;
                }

                Category chosenCat = curCats.get(spCategory.getSelectedItemPosition());
                Wallet chosenWallet = allWallets.get(spWallet.getSelectedItemPosition());

                if (txToEdit == null) {
                    Transaction newTx = new Transaction(null, type, amount, chosenCat.getId(), chosenWallet.getId(), date, time, note, System.currentTimeMillis());
                    db.addTransaction(newTx);
                    Toast.makeText(this, "Transaksi berhasil dicatat!", Toast.LENGTH_SHORT).show();
                } else {
                    txToEdit.setType(type);
                    txToEdit.setAmount(amount);
                    txToEdit.setCategoryId(chosenCat.getId());
                    txToEdit.setWalletId(chosenWallet.getId());
                    txToEdit.setTargetWalletId(null);
                    txToEdit.setDate(date);
                    txToEdit.setTime(time);
                    txToEdit.setNote(note);
                    db.updateTransaction(txToEdit);
                    Toast.makeText(this, "Transaksi berhasil diperbarui!", Toast.LENGTH_SHORT).show();
                }
            }

            dialog.dismiss();
            refreshCurrentFragment();
        });

        dialog.show();
    }

    // --- BUDGET DIALOG ---

    public void showAddBudgetDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_budget, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        Spinner spCat = dialogView.findViewById(R.id.spinner_budget_category);
        EditText etLimit = dialogView.findViewById(R.id.et_budget_limit);
        RupiahInputWatcher.attach(etLimit);

        Button btnCancel = dialogView.findViewById(R.id.btn_budget_cancel);
        Button btnSave = dialogView.findViewById(R.id.btn_budget_save);

        List<Category> expenseCats = new ArrayList<>();
        List<String> catNames = new ArrayList<>();
        for (Category c : db.getCategories()) {
            if ("expense".equals(c.getType())) {
                expenseCats.add(c);
                catNames.add(c.getName());
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, catNames);
        spCat.setAdapter(adapter);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            long rawLimit = RupiahInputWatcher.getRawValue(etLimit);
            if (rawLimit <= 0) {
                Toast.makeText(this, "Masukkan batas anggaran yang valid", Toast.LENGTH_SHORT).show();
                return;
            }
            double limit = (double) rawLimit;
            Category chosen = expenseCats.get(spCat.getSelectedItemPosition());
            String curMonth = DateUtils.getCurrentMonth();

            db.upsertBudget(chosen.getId(), limit, curMonth);
            Toast.makeText(this, "Anggaran berhasil disimpan", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            refreshCurrentFragment();
        });

        dialog.show();
    }

    // --- SAVINGS GOAL DIALOG ---

    public void showAddSavingsGoalDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_savings_goal, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        EditText etTitle = dialogView.findViewById(R.id.et_goal_title);
        EditText etTarget = dialogView.findViewById(R.id.et_goal_target);
        RupiahInputWatcher.attach(etTarget);

        EditText etDeadline = dialogView.findViewById(R.id.et_goal_deadline);
        Button btnCancel = dialogView.findViewById(R.id.btn_goal_cancel);
        Button btnSave = dialogView.findViewById(R.id.btn_goal_save);

        Calendar cal = Calendar.getInstance();
        etDeadline.setOnClickListener(v -> {
            DatePickerDialog dpd = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                String d = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth);
                etDeadline.setText(d);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            dpd.show();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            long rawTarget = RupiahInputWatcher.getRawValue(etTarget);
            String deadline = etDeadline.getText().toString().trim();

            if (title.isEmpty() || rawTarget <= 0 || deadline.isEmpty()) {
                Toast.makeText(this, "Mohon lengkapi semua kolom target dengan benar", Toast.LENGTH_SHORT).show();
                return;
            }

            SavingsGoal goal = new SavingsGoal(null, title, (double) rawTarget, 0, deadline, "ShieldCheck", "#0D9488");
            db.addSavingsGoal(goal);
            Toast.makeText(this, "Target tabungan baru berhasil dibuat!", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            refreshCurrentFragment();
        });

        dialog.show();
    }

    // --- SAVINGS ACTION DIALOG (DEPOSIT / WITHDRAW) ---

    public void showSavingsActionDialog(SavingsGoal goal, boolean isDeposit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_savings_action, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        TextView tvTitle = dialogView.findViewById(R.id.tv_savings_action_title);
        TextView tvSubtitle = dialogView.findViewById(R.id.tv_savings_action_subtitle);
        EditText etAmount = dialogView.findViewById(R.id.et_savings_action_amount);
        RupiahInputWatcher.attach(etAmount);

        Spinner spWallet = dialogView.findViewById(R.id.spinner_savings_action_wallet);
        EditText etNote = dialogView.findViewById(R.id.et_savings_action_note);
        Button btnCancel = dialogView.findViewById(R.id.btn_savings_action_cancel);
        Button btnSubmit = dialogView.findViewById(R.id.btn_savings_action_submit);

        tvTitle.setText(isDeposit ? "Setor ke Tabungan" : "Tarik dari Tabungan");
        tvSubtitle.setText(goal.getTitle() + " • Saldo Tabungan: " + CurrencyUtils.formatRupiah(goal.getCurrentAmount()));

        List<Wallet> wallets = db.getWallets();
        List<String> walletNames = new ArrayList<>();
        for (Wallet w : wallets) {
            walletNames.add(w.getName() + " (" + CurrencyUtils.formatRupiah(w.getBalance()) + ")");
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, walletNames);
        spWallet.setAdapter(adapter);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSubmit.setOnClickListener(v -> {
            long rawAmt = RupiahInputWatcher.getRawValue(etAmount);
            if (rawAmt <= 0) {
                Toast.makeText(this, "Nominal tidak valid", Toast.LENGTH_SHORT).show();
                return;
            }

            double amt = (double) rawAmt;
            if (!isDeposit && amt > goal.getCurrentAmount()) {
                Toast.makeText(this, "Nominal penarikan melebihi saldo tabungan!", Toast.LENGTH_SHORT).show();
                return;
            }

            Wallet chosen = wallets.get(spWallet.getSelectedItemPosition());
            String note = etNote.getText().toString().trim();

            if (isDeposit) {
                db.depositToSavings(goal.getId(), amt, chosen.getId(), note);
                Toast.makeText(this, "Setoran berhasil dicatat!", Toast.LENGTH_SHORT).show();
            } else {
                db.withdrawFromSavings(goal.getId(), amt, chosen.getId(), note);
                Toast.makeText(this, "Penarikan berhasil dicatat!", Toast.LENGTH_SHORT).show();
            }

            dialog.dismiss();
            refreshCurrentFragment();
        });

        dialog.show();
    }

    // --- WALLET DIALOG ---

    public void showAddWalletDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_wallet, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        EditText etName = dialogView.findViewById(R.id.et_wallet_name);
        Spinner spType = dialogView.findViewById(R.id.spinner_wallet_type);
        EditText etBalance = dialogView.findViewById(R.id.et_wallet_balance);
        RupiahInputWatcher.attach(etBalance);

        EditText etAcc = dialogView.findViewById(R.id.et_wallet_account);
        Button btnCancel = dialogView.findViewById(R.id.btn_wallet_cancel);
        Button btnSave = dialogView.findViewById(R.id.btn_wallet_save);

        String[] types = {"Tunai", "Bank", "E-Wallet"};
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types);
        spType.setAdapter(typeAdapter);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String acc = etAcc.getText().toString().trim();

            if (name.isEmpty()) {
                Toast.makeText(this, "Nama dompet tidak boleh kosong", Toast.LENGTH_SHORT).show();
                return;
            }

            String rawType = "cash";
            String defaultColor = "#16A34A";
            if (spType.getSelectedItemPosition() == 1) {
                rawType = "bank";
                defaultColor = "#2563EB";
            } else if (spType.getSelectedItemPosition() == 2) {
                rawType = "ewallet";
                defaultColor = "#0073AE";
            }

            double balance = (double) RupiahInputWatcher.getRawValue(etBalance);
            Wallet w = new Wallet(null, name, rawType, balance, "Wallet", defaultColor, acc);
            db.addWallet(w);

            Toast.makeText(this, "Dompet baru berhasil ditambahkan", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            refreshCurrentFragment();
        });

        dialog.show();
    }

    // --- TRANSFER DIALOG ---

    public void showTransferDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_transfer, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        Spinner spFrom = dialogView.findViewById(R.id.spinner_from_wallet);
        Spinner spTo = dialogView.findViewById(R.id.spinner_to_wallet);
        EditText etAmt = dialogView.findViewById(R.id.et_transfer_amount);
        RupiahInputWatcher.attach(etAmt);

        EditText etNote = dialogView.findViewById(R.id.et_transfer_note);
        Button btnCancel = dialogView.findViewById(R.id.btn_transfer_cancel);
        Button btnSubmit = dialogView.findViewById(R.id.btn_transfer_submit);

        List<Wallet> wallets = db.getWallets();
        List<String> names = new ArrayList<>();
        for (Wallet w : wallets) names.add(w.getName() + " (" + CurrencyUtils.formatRupiah(w.getBalance()) + ")");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names);
        spFrom.setAdapter(adapter);
        spTo.setAdapter(adapter);
        if (wallets.size() > 1) spTo.setSelection(1);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSubmit.setOnClickListener(v -> {
            int fromIdx = spFrom.getSelectedItemPosition();
            int toIdx = spTo.getSelectedItemPosition();

            if (fromIdx == toIdx) {
                Toast.makeText(this, "Dompet asal dan tujuan tidak boleh sama", Toast.LENGTH_SHORT).show();
                return;
            }

            long rawAmt = RupiahInputWatcher.getRawValue(etAmt);
            if (rawAmt <= 0) {
                Toast.makeText(this, "Nominal transfer tidak valid", Toast.LENGTH_SHORT).show();
                return;
            }

            double amt = (double) rawAmt;
            Wallet fromWallet = wallets.get(fromIdx);
            Wallet toWallet = wallets.get(toIdx);
            String note = etNote.getText().toString().trim();

            boolean success = db.transferFunds(fromWallet.getId(), toWallet.getId(), amt, note);
            if (success) {
                Toast.makeText(this, "Transfer antar dompet berhasil!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                refreshCurrentFragment();
            } else {
                Toast.makeText(this, "Gagal melakukan transfer", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    // --- CATEGORY DIALOG (CREATE & EDIT) ---

    public void showCategoryDialog(Category catToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_category, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        TextView tvTitle = dialogView.findViewById(R.id.tv_category_dialog_title);
        TextView btnExpense = dialogView.findViewById(R.id.btn_cat_type_expense);
        TextView btnIncome = dialogView.findViewById(R.id.btn_cat_type_income);
        EditText etName = dialogView.findViewById(R.id.et_category_name);
        Spinner spIcon = dialogView.findViewById(R.id.spinner_category_icon);
        Spinner spColor = dialogView.findViewById(R.id.spinner_category_color);
        Button btnCancel = dialogView.findViewById(R.id.btn_category_cancel);
        Button btnDelete = dialogView.findViewById(R.id.btn_category_delete);
        Button btnSave = dialogView.findViewById(R.id.btn_category_save);

        final boolean[] isExpense = {catToEdit == null || !"income".equalsIgnoreCase(catToEdit.getType())};

        Runnable updateTypeUI = () -> {
            if (isExpense[0]) {
                btnExpense.setBackgroundResource(R.drawable.bg_segment_selected);
                btnExpense.setTextColor(getResources().getColor(R.color.expense_red));
                btnIncome.setBackgroundResource(0);
                btnIncome.setTextColor(getResources().getColor(R.color.text_tertiary));
            } else {
                btnIncome.setBackgroundResource(R.drawable.bg_segment_selected);
                btnIncome.setTextColor(getResources().getColor(R.color.income_green));
                btnExpense.setBackgroundResource(0);
                btnExpense.setTextColor(getResources().getColor(R.color.text_tertiary));
            }
        };

        btnExpense.setOnClickListener(v -> {
            isExpense[0] = true;
            updateTypeUI.run();
        });
        btnIncome.setOnClickListener(v -> {
            isExpense[0] = false;
            updateTypeUI.run();
        });
        updateTypeUI.run();

        // Icon Options
        String[] iconOptions = {"Makanan & Minuman", "Transportasi", "Belanja & Belanjaan", "Tagihan & Utilitas", "Hiburan & Rekreasi", "Kesehatan & Medis", "Pendidikan", "Pulsa & Paket Data", "Rumah & Properti", "Pakaian & Fashion", "Perawatan Diri", "Sosial & Donasi", "Langganan Layanan", "Perjalanan & Travel", "Gaji Pokok", "Freelance & Proyek", "Investasi Finansial", "Bonus & THR", "Uang Saku", "Hadiah & Kado", "Usaha & Bisnis", "Penjualan Barang", "Cashback & Promo", "Lainnya"};
        String[] iconCodes = {"Utensils", "Car", "ShoppingBag", "Zap", "Film", "HeartPulse", "GraduationCap", "Smartphone", "Home", "Shirt", "Sparkles", "Heart", "CreditCard", "Plane", "Briefcase", "Laptop", "TrendingUp", "Award", "Wallet", "Gift", "Store", "Tag", "ArrowDownCircle", "MoreHorizontal"};
        ArrayAdapter<String> iconAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, iconOptions);
        spIcon.setAdapter(iconAdapter);

        // Color Options
        String[] colorNames = {"Merah", "Biru", "Hijau", "Ungu", "Oranye", "Merah Muda", "Teal", "Kuning", "Indigo", "Abu-abu"};
        String[] colorHexes = {"#EF4444", "#3B82F6", "#10B981", "#8B5CF6", "#F97316", "#EC4899", "#14B8A6", "#F59E0B", "#6366F1", "#64748B"};
        ArrayAdapter<String> colorAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, colorNames);
        spColor.setAdapter(colorAdapter);

        if (catToEdit != null) {
            tvTitle.setText("Edit Kategori");
            etName.setText(catToEdit.getName());
            // Match icon
            for (int i = 0; i < iconCodes.length; i++) {
                if (iconCodes[i].equalsIgnoreCase(catToEdit.getIcon())) {
                    spIcon.setSelection(i);
                    break;
                }
            }
            // Match color
            for (int i = 0; i < colorHexes.length; i++) {
                if (colorHexes[i].equalsIgnoreCase(catToEdit.getColor())) {
                    spColor.setSelection(i);
                    break;
                }
            }

            if (catToEdit.isCustom()) {
                btnDelete.setVisibility(View.VISIBLE);
                btnDelete.setOnClickListener(v -> {
                    if (db.isCategoryInUse(catToEdit.getId())) {
                        Toast.makeText(this, "Kategori tidak dapat dihapus karena masih digunakan dalam riwayat transaksi", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (db.isCategoryInBudget(catToEdit.getId())) {
                        Toast.makeText(this, "Kategori tidak dapat dihapus karena masih digunakan dalam target anggaran", Toast.LENGTH_LONG).show();
                        return;
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("Hapus Kategori?")
                            .setMessage("Apakah Anda yakin ingin menghapus kategori \"" + catToEdit.getName() + "\"?")
                            .setPositiveButton("Hapus", (d, which) -> {
                                db.deleteCategory(catToEdit.getId());
                                Toast.makeText(this, "Kategori berhasil dihapus", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                                refreshCurrentFragment();
                            })
                            .setNegativeButton("Batal", null)
                            .show();
                });
            }
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "Nama kategori tidak boleh kosong", Toast.LENGTH_SHORT).show();
                return;
            }

            String type = isExpense[0] ? "expense" : "income";
            String chosenIcon = iconCodes[spIcon.getSelectedItemPosition()];
            String chosenColor = colorHexes[spColor.getSelectedItemPosition()];

            // Check duplicate name
            for (Category c : db.getCategories()) {
                if (c.getName().equalsIgnoreCase(name) && (catToEdit == null || !c.getId().equals(catToEdit.getId()))) {
                    Toast.makeText(this, "Kategori dengan nama \"" + name + "\" sudah ada", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            if (catToEdit == null) {
                Category newCat = new Category(null, name, type, chosenIcon, chosenColor, true);
                db.addCategory(newCat);
                Toast.makeText(this, "Kategori baru berhasil ditambahkan!", Toast.LENGTH_SHORT).show();
            } else {
                catToEdit.setName(name);
                catToEdit.setType(type);
                catToEdit.setIcon(chosenIcon);
                catToEdit.setColor(chosenColor);
                db.updateCategory(catToEdit);
                Toast.makeText(this, "Kategori berhasil diperbarui!", Toast.LENGTH_SHORT).show();
            }

            dialog.dismiss();
            refreshCurrentFragment();
        });

        dialog.show();
    }

    // --- CHANGE PIN DIALOG ---

    public void showChangePinDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_change_pin, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        EditText etOld = dialogView.findViewById(R.id.et_old_pin);
        EditText etNew = dialogView.findViewById(R.id.et_new_pin);
        EditText etConfirm = dialogView.findViewById(R.id.et_confirm_pin);
        Button btnCancel = dialogView.findViewById(R.id.btn_pin_cancel);
        Button btnSave = dialogView.findViewById(R.id.btn_pin_save);

        UserProfile p = db.getProfile();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String oldPin = etOld.getText().toString().trim();
            String newPin = etNew.getText().toString().trim();
            String confirmPin = etConfirm.getText().toString().trim();

            String current = p.getPinCode() != null ? p.getPinCode() : "123456";
            if (!oldPin.equals(current)) {
                Toast.makeText(this, "PIN lama Anda tidak sesuai", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPin.length() != 6) {
                Toast.makeText(this, "PIN baru harus terdiri dari 6 digit angka", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPin.equals(confirmPin)) {
                Toast.makeText(this, "Konfirmasi PIN baru tidak cocok", Toast.LENGTH_SHORT).show();
                return;
            }

            p.setPinCode(newPin);
            p.setLastPinUpdate("Hari ini • " + DateUtils.getCurrentTime() + " WIB");
            db.updateProfile(p);

            Toast.makeText(this, "PIN 6-digit berhasil diperbarui!", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            refreshCurrentFragment();
        });

        dialog.show();
    }

    // --- EDIT NAME DIALOG ---

    public void showEditNameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_name, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        EditText etName = dialogView.findViewById(R.id.et_edit_name);
        Button btnCancel = dialogView.findViewById(R.id.btn_name_cancel);
        Button btnSave = dialogView.findViewById(R.id.btn_name_save);

        UserProfile p = db.getProfile();
        etName.setText(p.getName());

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String newName = etName.getText().toString().trim();
            if (newName.isEmpty()) {
                Toast.makeText(this, "Nama tidak boleh kosong", Toast.LENGTH_SHORT).show();
                return;
            }

            p.setName(newName);
            db.updateProfile(p);
            Toast.makeText(this, "Nama profil diperbarui", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            refreshCurrentFragment();
        });

        dialog.show();
    }
}
