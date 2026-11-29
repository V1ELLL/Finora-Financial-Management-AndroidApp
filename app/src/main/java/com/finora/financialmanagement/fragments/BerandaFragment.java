package com.finora.financialmanagement.fragments;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.activities.MainActivity;
import com.finora.financialmanagement.database.DatabaseHelper;
import com.finora.financialmanagement.models.Budget;
import com.finora.financialmanagement.models.BudgetAnalysis;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.SavingsGoal;
import com.finora.financialmanagement.models.Transaction;
import com.finora.financialmanagement.models.UserProfile;
import com.finora.financialmanagement.models.Wallet;
import com.finora.financialmanagement.utils.CategoryIconHelper;
import com.finora.financialmanagement.utils.CurrencyUtils;
import com.finora.financialmanagement.utils.DateUtils;
import com.finora.financialmanagement.utils.FinanceUtils;

import java.util.List;

public class BerandaFragment extends Fragment {

    private DatabaseHelper db;
    private TextView tvTotalBalance;
    private ImageButton btnToggleBalance;
    private TextView tvMonthlyIncome;
    private TextView tvMonthlyExpense;
    private TextView tvMonthlyNet;
    private LinearLayout llRecentTxContainer;
    private TextView tvNoTransactions;
    private TextView btnSeeAll;
    private LinearLayout llBudgetsContainer;
    private TextView tvNoBudgets;
    private TextView btnAddBudget;
    private LinearLayout llSavingsContainer;
    private TextView btnAddSavings;
    private TextView tvNoSavings;

    private boolean hideBalance = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_beranda, container, false);
        db = DatabaseHelper.getInstance(requireContext());

        tvTotalBalance = view.findViewById(R.id.tv_total_balance);
        btnToggleBalance = view.findViewById(R.id.btn_toggle_balance);
        tvMonthlyIncome = view.findViewById(R.id.tv_monthly_income);
        tvMonthlyExpense = view.findViewById(R.id.tv_monthly_expense);
        tvMonthlyNet = view.findViewById(R.id.tv_monthly_net);

        btnSeeAll = view.findViewById(R.id.btn_see_all);
        llBudgetsContainer = view.findViewById(R.id.ll_budgets_container);
        tvNoBudgets = view.findViewById(R.id.tv_no_budgets);
        btnAddBudget = view.findViewById(R.id.btn_add_budget);

        llSavingsContainer = view.findViewById(R.id.ll_savings_container);
        btnAddSavings = view.findViewById(R.id.btn_add_savings);
        tvNoSavings = view.findViewById(R.id.tv_no_savings);

        // Find or create transaction container inside card
        View cardTx = view.findViewById(R.id.lv_recent_transactions);
        if (cardTx != null && cardTx.getParent() instanceof LinearLayout) {
            ViewGroup parent = (ViewGroup) cardTx.getParent();
            int idx = parent.indexOfChild(cardTx);
            parent.removeView(cardTx);

            llRecentTxContainer = new LinearLayout(requireContext());
            llRecentTxContainer.setOrientation(LinearLayout.VERTICAL);
            parent.addView(llRecentTxContainer, idx);
        }
        tvNoTransactions = view.findViewById(R.id.tv_no_transactions);

        UserProfile profile = db.getProfile();
        hideBalance = profile.isHideBalance();

        btnToggleBalance.setOnClickListener(v -> {
            hideBalance = !hideBalance;
            profile.setHideBalance(hideBalance);
            db.updateProfile(profile);
            updateBalanceDisplay();
        });

        btnSeeAll.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_transaksi);
            }
        });

        btnAddBudget.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showAddBudgetDialog();
            }
        });

        btnAddSavings.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showAddSavingsGoalDialog();
            }
        });

        loadData();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    public void loadData() {
        if (!isAdded()) return;

        updateBalanceDisplay();

        // Monthly cashflow
        String currentMonth = DateUtils.getCurrentMonth();
        List<Transaction> allTx = db.getTransactions();
        FinanceUtils.Cashflow cf = FinanceUtils.calculateCashflow(allTx, currentMonth + "-01", currentMonth + "-31");

        tvMonthlyIncome.setText("+" + CurrencyUtils.formatRupiah(cf.income));
        tvMonthlyExpense.setText("-" + CurrencyUtils.formatRupiah(cf.expense));
        tvMonthlyNet.setText(CurrencyUtils.formatRupiah(cf.net, true));
        tvMonthlyNet.setTextColor(cf.net >= 0 ? Color.parseColor("#16A34A") : Color.parseColor("#DC2626"));

        // Recent transactions (top 5)
        if (llRecentTxContainer != null) {
            llRecentTxContainer.removeAllViews();
            int limit = Math.min(5, allTx.size());
            if (limit == 0) {
                if (tvNoTransactions != null) tvNoTransactions.setVisibility(View.VISIBLE);
            } else {
                if (tvNoTransactions != null) tvNoTransactions.setVisibility(View.GONE);
                LayoutInflater inflater = LayoutInflater.from(requireContext());
                List<Category> cats = db.getCategories();
                List<Wallet> wallets = db.getWallets();

                for (int i = 0; i < limit; i++) {
                    Transaction t = allTx.get(i);
                    View item = inflater.inflate(R.layout.item_transaction, llRecentTxContainer, false);
                    bindTransactionItem(item, t, cats, wallets);
                    llRecentTxContainer.addView(item);
                }
            }
        }

        // Budgets
        loadBudgets(currentMonth, allTx);

        // Savings Goals
        loadSavingsGoals();
    }

    private void updateBalanceDisplay() {
        List<Wallet> wallets = db.getWallets();
        double total = 0;
        for (Wallet w : wallets) total += w.getBalance();

        if (hideBalance) {
            tvTotalBalance.setText("••••••••");
            btnToggleBalance.setImageResource(R.drawable.ic_visibility_off);
        } else {
            tvTotalBalance.setText(CurrencyUtils.formatRupiah(total));
            btnToggleBalance.setImageResource(R.drawable.ic_visibility);
        }
    }

    private void bindTransactionItem(View item, Transaction t, List<Category> cats, List<Wallet> wallets) {
        TextView tvCat = item.findViewById(R.id.tv_category_name);
        TextView tvDate = item.findViewById(R.id.tv_date);
        TextView tvWallet = item.findViewById(R.id.tv_wallet_name);
        TextView tvAmt = item.findViewById(R.id.tv_amount);
        ImageView ivIcon = item.findViewById(R.id.iv_category_icon);
        TextView tvEmoji = item.findViewById(R.id.tv_category_icon_emoji);
        View flIcon = item.findViewById(R.id.fl_category_icon);

        tvDate.setText(DateUtils.formatIndonesianDate(t.getDate()));

        boolean isTransfer = "transfer".equals(t.getType());
        boolean isInc = "income".equals(t.getType());

        if (isTransfer) {
            String srcName = "Dompet Asal";
            String tgtName = "Dompet Tujuan";
            for (Wallet w : wallets) {
                if (w.getId().equals(t.getWalletId())) srcName = w.getName();
                if (w.getId().equals(t.getTargetWalletId())) tgtName = w.getName();
            }
            tvCat.setText(srcName + " → " + tgtName);
            tvWallet.setText("Transfer Antar-Dompet");
            tvAmt.setText(CurrencyUtils.formatRupiah(t.getAmount()));
            tvAmt.setTextColor(ContextCompat.getColor(requireContext(), R.color.transfer_blue));

            if (ivIcon != null) {
                ivIcon.setVisibility(View.VISIBLE);
                ivIcon.setImageResource(R.drawable.ic_transfer);
                ivIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.transfer_blue));
            }
            if (tvEmoji != null) tvEmoji.setVisibility(View.GONE);

            int transferBg = ContextCompat.getColor(requireContext(), R.color.transfer_blue_bg);
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(transferBg);
            if (flIcon != null) flIcon.setBackground(bg);
        } else {
            Category chosenCat = null;
            String catName = "Lainnya";
            for (Category c : cats) {
                if (c.getId().equals(t.getCategoryId())) {
                    chosenCat = c;
                    catName = c.getName();
                    break;
                }
            }
            tvCat.setText(catName);

            String wName = "Utama";
            for (Wallet w : wallets) {
                if (w.getId().equals(t.getWalletId())) {
                    wName = w.getName();
                    break;
                }
            }
            tvWallet.setText(wName);

            tvAmt.setText(CurrencyUtils.formatRupiah(isInc ? t.getAmount() : -t.getAmount(), isInc));
            tvAmt.setTextColor(ContextCompat.getColor(requireContext(), isInc ? R.color.income_green : R.color.expense_red));

            int catColor = Color.parseColor("#64748B");
            try {
                if (chosenCat != null && chosenCat.getColor() != null) {
                    catColor = Color.parseColor(chosenCat.getColor());
                }
            } catch (Exception ignored) {}

            int iconRes = CategoryIconHelper.getCategoryIconRes(chosenCat, t.getCategoryId(), isInc);
            if (iconRes != 0 && ivIcon != null) {
                ivIcon.setVisibility(View.VISIBLE);
                ivIcon.setImageResource(iconRes);
                ivIcon.setColorFilter(catColor);
                if (tvEmoji != null) tvEmoji.setVisibility(View.GONE);
            } else {
                if (ivIcon != null) ivIcon.setVisibility(View.GONE);
                if (tvEmoji != null) {
                    tvEmoji.setVisibility(View.VISIBLE);
                    tvEmoji.setText(getCatEmoji(t.getCategoryId(), isInc));
                }
            }

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            int alphaColor = Color.argb(35, Color.red(catColor), Color.green(catColor), Color.blue(catColor));
            bg.setColor(alphaColor);
            if (flIcon != null) flIcon.setBackground(bg);
        }

        item.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showTransactionDialog(t);
            }
        });
    }

    private void loadBudgets(String currentMonth, List<Transaction> allTx) {
        llBudgetsContainer.removeAllViews();
        List<Budget> budgets = db.getBudgets(currentMonth);
        List<Category> cats = db.getCategories();

        if (budgets.isEmpty()) {
            tvNoBudgets.setVisibility(View.VISIBLE);
        } else {
            tvNoBudgets.setVisibility(View.GONE);
            List<BudgetAnalysis> analyses = FinanceUtils.analyzeBudgets(budgets, cats, allTx, currentMonth);
            LayoutInflater inflater = LayoutInflater.from(requireContext());

            for (BudgetAnalysis ba : analyses) {
                View bView = inflater.inflate(R.layout.item_budget, llBudgetsContainer, false);
                TextView tvName = bView.findViewById(R.id.tv_budget_category);
                TextView tvBadge = bView.findViewById(R.id.tv_budget_badge);
                ProgressBar pb = bView.findViewById(R.id.pb_budget);
                TextView tvSpent = bView.findViewById(R.id.tv_budget_spent);
                TextView tvRemaining = bView.findViewById(R.id.tv_budget_remaining);

                tvName.setText(ba.getCategory().getName());
                tvSpent.setText("Terpakai: " + CurrencyUtils.formatRupiah(ba.getSpent()) + " / " + CurrencyUtils.formatRupiah(ba.getBudget().getMonthlyLimit()));
                tvRemaining.setText("Sisa: " + CurrencyUtils.formatRupiah(ba.getRemaining()));

                int actualPct = ba.getPercentage();
                int progressWidth = Math.min(Math.max(actualPct, 0), 100);

                pb.setMax(100);
                pb.setProgress(progressWidth);

                int colorRed = Color.parseColor("#DC2626");
                int colorGreen = Color.parseColor("#16A34A");

                Drawable d = pb.getProgressDrawable();
                if (d != null) {
                    pb.setProgressDrawable(d.mutate());
                }

                if (actualPct > 100 || "overbudget".equals(ba.getStatus())) {
                    tvBadge.setText("Overbudget (" + actualPct + "%)");
                    tvBadge.setTextColor(colorRed);
                    tvBadge.setBackgroundResource(R.drawable.bg_expense_chip);
                    applyProgressBarColor(pb, colorRed);
                } else if (actualPct == 100 || "batas".equals(ba.getStatus())) {
                    tvBadge.setText("Batas Anggaran (100%)");
                    tvBadge.setTextColor(colorRed);
                    tvBadge.setBackgroundResource(R.drawable.bg_expense_chip);
                    applyProgressBarColor(pb, colorRed);
                } else {
                    tvBadge.setText("Aman (" + actualPct + "%)");
                    tvBadge.setTextColor(colorGreen);
                    tvBadge.setBackgroundResource(R.drawable.bg_income_chip);
                    applyProgressBarColor(pb, colorGreen);
                }

                llBudgetsContainer.addView(bView);
            }
        }
    }

    private void loadSavingsGoals() {
        llSavingsContainer.removeAllViews();
        List<SavingsGoal> goals = db.getSavingsGoals();
        if (tvNoSavings != null) {
            tvNoSavings.setVisibility(goals.isEmpty() ? View.VISIBLE : View.GONE);
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (SavingsGoal g : goals) {
            View sView = inflater.inflate(R.layout.item_savings_goal, llSavingsContainer, false);
            TextView tvTitle = sView.findViewById(R.id.tv_savings_title);
            TextView tvDeadline = sView.findViewById(R.id.tv_savings_deadline);
            ProgressBar pb = sView.findViewById(R.id.pb_savings);
            TextView tvAmt = sView.findViewById(R.id.tv_savings_amount);
            TextView btnDeposit = sView.findViewById(R.id.btn_savings_deposit);
            TextView btnWithdraw = sView.findViewById(R.id.btn_savings_withdraw);

            tvTitle.setText(g.getTitle());
            tvDeadline.setText("Target: " + DateUtils.formatIndonesianDate(g.getDeadline()));

            int pct = 0;
            if (g.getTargetAmount() > 0) {
                pct = (int) Math.round((g.getCurrentAmount() / g.getTargetAmount()) * 100.0);
            }
            int visualProgress = Math.min(Math.max(pct, 0), 100);

            pb.setMax(100);
            pb.setProgress(visualProgress);

            Drawable d = pb.getProgressDrawable();
            if (d != null) {
                pb.setProgressDrawable(d.mutate());
            }

            int goalColor = Color.parseColor("#0D9488");
            try {
                if (g.getColor() != null && !g.getColor().isEmpty()) {
                    goalColor = Color.parseColor(g.getColor());
                }
            } catch (Exception ignored) {}
            applyProgressBarColor(pb, goalColor);

            tvAmt.setText(CurrencyUtils.formatRupiah(g.getCurrentAmount()) + " / " + CurrencyUtils.formatRupiah(g.getTargetAmount()) + " (" + pct + "%)");

            btnDeposit.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showSavingsActionDialog(g, true);
                }
            });

            btnWithdraw.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showSavingsActionDialog(g, false);
                }
            });

            llSavingsContainer.addView(sView);
        }
    }

    private void applyProgressBarColor(ProgressBar pb, int color) {
        pb.setProgressTintList(ColorStateList.valueOf(color));
        Drawable d = pb.getProgressDrawable();
        if (d instanceof LayerDrawable) {
            LayerDrawable ld = (LayerDrawable) d;
            Drawable progressLayer = ld.findDrawableByLayerId(android.R.id.progress);
            if (progressLayer != null) {
                progressLayer.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
            }
        }
    }

    private String getCatEmoji(String catId, boolean isIncome) {
        if (catId == null) return "💳";
        switch (catId) {
            case "cat_food": return "🍔";
            case "cat_transport": return "🚗";
            case "cat_shopping": return "🛍️";
            case "cat_bills": return "⚡";
            case "cat_entertainment": return "🎬";
            case "cat_health": return "💊";
            case "cat_education": return "🎓";
            case "cat_pulsa": return "📱";
            case "cat_home": return "🏠";
            case "cat_fashion": return "👕";
            case "cat_selfcare": return "✨";
            case "cat_social": return "❤️";
            case "cat_subscription": return "💳";
            case "cat_travel": return "✈️";
            case "cat_salary": return "💼";
            case "cat_freelance": return "💻";
            case "cat_invest": return "📈";
            case "cat_bonus": return "🏆";
            case "cat_allowance": return "👛";
            case "cat_gift": return "🎁";
            case "cat_business": return "🏪";
            case "cat_selling": return "🏷️";
            case "cat_cashback": return "🪙";
            case "cat_other_inc": return "➕";
            default: return isIncome ? "💰" : "💳";
        }
    }
}
