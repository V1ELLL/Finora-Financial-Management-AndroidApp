package com.finora.financialmanagement.adapters;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.Transaction;
import com.finora.financialmanagement.models.Wallet;
import com.finora.financialmanagement.utils.CategoryIconHelper;
import com.finora.financialmanagement.utils.CurrencyUtils;
import com.finora.financialmanagement.utils.DateUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    public interface OnTransactionClickListener {
        void onTransactionClick(Transaction transaction);
    }

    private List<Transaction> transactions = new ArrayList<>();
    private Map<String, Category> categoryMap = new HashMap<>();
    private Map<String, Wallet> walletMap = new HashMap<>();
    private OnTransactionClickListener listener;

    public TransactionAdapter(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<Transaction> transactions, List<Category> categories, List<Wallet> wallets) {
        this.transactions = transactions != null ? transactions : new ArrayList<Transaction>();
        this.categoryMap.clear();
        if (categories != null) {
            for (Category c : categories) this.categoryMap.put(c.getId(), c);
        }
        this.walletMap.clear();
        if (wallets != null) {
            for (Wallet w : wallets) this.walletMap.put(w.getId(), w);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction tx = transactions.get(position);
        Category cat = categoryMap.get(tx.getCategoryId());
        Wallet wallet = walletMap.get(tx.getWalletId());

        String dateFormatted = DateUtils.formatIndonesianDate(tx.getDate());
        if (tx.getTime() != null && !tx.getTime().isEmpty()) {
            dateFormatted += " • " + tx.getTime();
        }
        holder.tvDate.setText(dateFormatted);

        if (tx.getNote() != null && !tx.getNote().trim().isEmpty()) {
            holder.tvNote.setVisibility(View.VISIBLE);
            holder.tvNote.setText(tx.getNote());
        } else {
            holder.tvNote.setVisibility(View.GONE);
        }

        boolean isTransfer = "transfer".equals(tx.getType());
        boolean isIncome = "income".equals(tx.getType());

        if (isTransfer) {
            Wallet targetWallet = walletMap.get(tx.getTargetWalletId());
            String srcName = wallet != null ? wallet.getName() : "Dompet Asal";
            String tgtName = targetWallet != null ? targetWallet.getName() : "Dompet Tujuan";

            holder.tvCategoryName.setText(srcName + " → " + tgtName);
            holder.tvWalletName.setText("Transfer Antar-Dompet");

            holder.tvAmount.setText(CurrencyUtils.formatRupiah(tx.getAmount()));
            holder.tvAmount.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.transfer_blue));

            if (holder.ivCategoryIcon != null) {
                holder.ivCategoryIcon.setVisibility(View.VISIBLE);
                holder.ivCategoryIcon.setImageResource(R.drawable.ic_transfer);
                holder.ivCategoryIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.transfer_blue));
            }
            holder.tvIconEmoji.setVisibility(View.GONE);

            int transferBg = ContextCompat.getColor(holder.itemView.getContext(), R.color.transfer_blue_bg);
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(transferBg);
            holder.flCategoryIcon.setBackground(bg);
        } else {
            String catName = cat != null ? cat.getName() : "Lainnya";
            holder.tvCategoryName.setText(catName);

            String walletName = wallet != null ? wallet.getName() : "Utama";
            holder.tvWalletName.setText(walletName);

            if (isIncome) {
                holder.tvAmount.setText(CurrencyUtils.formatRupiah(tx.getAmount(), true));
                holder.tvAmount.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.income_green));
            } else {
                holder.tvAmount.setText(CurrencyUtils.formatRupiah(-tx.getAmount(), false));
                holder.tvAmount.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.expense_red));
            }

            int catColor = Color.parseColor("#64748B");
            try {
                if (cat != null && cat.getColor() != null) {
                    catColor = Color.parseColor(cat.getColor());
                }
            } catch (Exception ignored) {}

            int iconRes = CategoryIconHelper.getCategoryIconRes(cat, tx.getCategoryId(), isIncome);
            if (iconRes != 0 && holder.ivCategoryIcon != null) {
                holder.ivCategoryIcon.setVisibility(View.VISIBLE);
                holder.ivCategoryIcon.setImageResource(iconRes);
                holder.ivCategoryIcon.setColorFilter(catColor);
                holder.tvIconEmoji.setVisibility(View.GONE);
            } else {
                if (holder.ivCategoryIcon != null) holder.ivCategoryIcon.setVisibility(View.GONE);
                holder.tvIconEmoji.setVisibility(View.VISIBLE);
                holder.tvIconEmoji.setText(getCategoryEmoji(cat, tx.getCategoryId(), isIncome));
            }

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            int alphaColor = Color.argb(35, Color.red(catColor), Color.green(catColor), Color.blue(catColor));
            bg.setColor(alphaColor);
            holder.flCategoryIcon.setBackground(bg);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onTransactionClick(tx);
        });
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    private String getCategoryEmoji(Category cat, String catId, boolean isIncome) {
        if (cat != null && cat.getIcon() != null && !cat.getIcon().isEmpty()) {
            String icon = cat.getIcon();
            if (icon.length() <= 2 || Character.isSurrogate(icon.charAt(0))) {
                return icon;
            }
            switch (icon) {
                case "Utensils": return "🍔";
                case "Car": return "🚗";
                case "ShoppingBag": return "🛍️";
                case "Zap": return "⚡";
                case "Film": return "🎬";
                case "HeartPulse": return "💊";
                case "GraduationCap": return "🎓";
                case "Smartphone": return "📱";
                case "Home": return "🏠";
                case "Shirt": return "👕";
                case "Sparkles": return "✨";
                case "Heart": return "❤️";
                case "CreditCard": return "💳";
                case "Plane": return "✈️";
                case "Briefcase": return "💼";
                case "Laptop": return "💻";
                case "TrendingUp": return "📈";
                case "Award": return "🏆";
                case "Wallet": return "👛";
                case "Gift": return "🎁";
                case "Store": return "🏪";
                case "Tag": return "🏷️";
                case "ArrowDownCircle": return "🪙";
                case "PlusCircle": return "➕";
                case "MoreHorizontal": return "📦";
            }
        }
        if (catId != null) {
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
            }
        }
        return isIncome ? "💰" : "💳";
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        FrameLayout flCategoryIcon;
        ImageView ivCategoryIcon;
        TextView tvIconEmoji;
        TextView tvCategoryName;
        TextView tvDate;
        TextView tvWalletName;
        TextView tvNote;
        TextView tvAmount;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            flCategoryIcon = itemView.findViewById(R.id.fl_category_icon);
            ivCategoryIcon = itemView.findViewById(R.id.iv_category_icon);
            tvIconEmoji = itemView.findViewById(R.id.tv_category_icon_emoji);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvWalletName = itemView.findViewById(R.id.tv_wallet_name);
            tvNote = itemView.findViewById(R.id.tv_note);
            tvAmount = itemView.findViewById(R.id.tv_amount);
        }
    }
}
