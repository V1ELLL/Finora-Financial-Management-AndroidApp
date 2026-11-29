package com.finora.financialmanagement.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.models.Wallet;
import com.finora.financialmanagement.utils.CurrencyUtils;

import java.util.ArrayList;
import java.util.List;

public class WalletAdapter extends RecyclerView.Adapter<WalletAdapter.ViewHolder> {

    public interface OnWalletClickListener {
        void onWalletClick(Wallet wallet);
    }

    private List<Wallet> wallets = new ArrayList<>();
    private OnWalletClickListener listener;

    public WalletAdapter(OnWalletClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<Wallet> wallets) {
        this.wallets = wallets != null ? wallets : new ArrayList<Wallet>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_wallet, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Wallet w = wallets.get(position);
        holder.tvWalletName.setText(w.getName());
        holder.tvWalletBalance.setText(CurrencyUtils.formatRupiah(w.getBalance()));

        String typeStr = "Kas";
        if ("bank".equalsIgnoreCase(w.getType())) typeStr = "Bank";
        else if ("ewallet".equalsIgnoreCase(w.getType())) typeStr = "E-Wallet";
        holder.tvTypeBadge.setText(typeStr);

        if (w.getAccountNumber() != null && !w.getAccountNumber().trim().isEmpty()) {
            holder.tvAccount.setVisibility(View.VISIBLE);
            holder.tvAccount.setText(w.getAccountNumber());
        } else {
            holder.tvAccount.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onWalletClick(w);
        });
    }

    @Override
    public int getItemCount() {
        return wallets.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvWalletName;
        TextView tvTypeBadge;
        TextView tvAccount;
        TextView tvWalletBalance;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvWalletName = itemView.findViewById(R.id.tv_wallet_name);
            tvTypeBadge = itemView.findViewById(R.id.tv_wallet_type_badge);
            tvAccount = itemView.findViewById(R.id.tv_wallet_account);
            tvWalletBalance = itemView.findViewById(R.id.tv_wallet_balance);
        }
    }
}
