package com.finora.financialmanagement.fragments;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.activities.MainActivity;
import com.finora.financialmanagement.adapters.TransactionAdapter;
import com.finora.financialmanagement.database.DatabaseHelper;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.Transaction;
import com.finora.financialmanagement.models.Wallet;

import java.util.ArrayList;
import java.util.List;

public class TransaksiFragment extends Fragment {

    private DatabaseHelper db;
    private EditText etSearch;
    private TextView btnExportCsv;
    private TextView chipAll;
    private TextView chipExpense;
    private TextView chipIncome;
    private TextView chipTransfer;
    private Spinner spWallet;
    private Spinner spCategory;
    private RecyclerView rvTransactions;
    private LinearLayout llEmptyState;
    private TextView btnResetFilter;

    private TransactionAdapter adapter;
    private List<Transaction> allTransactions = new ArrayList<>();
    private List<Category> allCategories = new ArrayList<>();
    private List<Wallet> allWallets = new ArrayList<>();

    private String selectedType = "all"; // all, expense, income
    private String selectedWalletId = "all";
    private String selectedCategoryId = "all";
    private String searchQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaksi, container, false);
        db = DatabaseHelper.getInstance(requireContext());

        etSearch = view.findViewById(R.id.et_search);
        btnExportCsv = view.findViewById(R.id.btn_export_csv);
        chipAll = view.findViewById(R.id.chip_all);
        chipExpense = view.findViewById(R.id.chip_expense);
        chipIncome = view.findViewById(R.id.chip_income);
        chipTransfer = view.findViewById(R.id.chip_transfer);
        spWallet = view.findViewById(R.id.spinner_wallet);
        spCategory = view.findViewById(R.id.spinner_category);
        rvTransactions = view.findViewById(R.id.rv_transactions);
        llEmptyState = view.findViewById(R.id.ll_empty_state);
        btnResetFilter = view.findViewById(R.id.btn_reset_filter);

        rvTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TransactionAdapter(tx -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showTransactionDialog(tx);
            }
        });
        rvTransactions.setAdapter(adapter);

        setupFilters();
        loadData();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void setupFilters() {
        chipAll.setOnClickListener(v -> setTypeFilter("all"));
        chipExpense.setOnClickListener(v -> setTypeFilter("expense"));
        chipIncome.setOnClickListener(v -> setTypeFilter("income"));
        if (chipTransfer != null) {
            chipTransfer.setOnClickListener(v -> setTypeFilter("transfer"));
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase();
                applyFilters();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnExportCsv.setOnClickListener(v -> exportCsv());
        btnResetFilter.setOnClickListener(v -> {
            selectedType = "all";
            selectedWalletId = "all";
            selectedCategoryId = "all";
            searchQuery = "";
            etSearch.setText("");
            spWallet.setSelection(0);
            spCategory.setSelection(0);
            updateChipStyles();
            applyFilters();
        });
    }

    public void loadData() {
        if (!isAdded()) return;

        allTransactions = db.getTransactions();
        allCategories = db.getCategories();
        allWallets = db.getWallets();

        setupSpinners();
        updateChipStyles();
        applyFilters();
    }

    private void setupSpinners() {
        // Wallet Spinner
        List<String> wNames = new ArrayList<>();
        wNames.add("Semua Dompet");
        for (Wallet w : allWallets) wNames.add(w.getName());

        ArrayAdapter<String> wAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, wNames);
        spWallet.setAdapter(wAdapter);
        spWallet.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedWalletId = position == 0 ? "all" : allWallets.get(position - 1).getId();
                applyFilters();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Category Spinner
        List<String> cNames = new ArrayList<>();
        cNames.add("Semua Kategori");
        for (Category c : allCategories) cNames.add(c.getName());

        ArrayAdapter<String> cAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, cNames);
        spCategory.setAdapter(cAdapter);
        spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCategoryId = position == 0 ? "all" : allCategories.get(position - 1).getId();
                applyFilters();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setTypeFilter(String type) {
        selectedType = type;
        updateChipStyles();
        applyFilters();
    }

    private void updateChipStyles() {
        chipAll.setBackgroundResource("all".equals(selectedType) ? R.drawable.bg_segment_selected : R.drawable.bg_segment_container);
        chipExpense.setBackgroundResource("expense".equals(selectedType) ? R.drawable.bg_expense_chip : R.drawable.bg_segment_container);
        chipIncome.setBackgroundResource("income".equals(selectedType) ? R.drawable.bg_income_chip : R.drawable.bg_segment_container);
        if (chipTransfer != null) {
            chipTransfer.setBackgroundResource("transfer".equals(selectedType) ? R.drawable.bg_transfer_chip : R.drawable.bg_segment_container);
        }

        int inactiveColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_secondary);
        chipAll.setTextColor("all".equals(selectedType) ? androidx.core.content.ContextCompat.getColor(requireContext(), R.color.finora_blue) : inactiveColor);
        chipExpense.setTextColor("expense".equals(selectedType) ? androidx.core.content.ContextCompat.getColor(requireContext(), R.color.expense_red) : inactiveColor);
        chipIncome.setTextColor("income".equals(selectedType) ? androidx.core.content.ContextCompat.getColor(requireContext(), R.color.income_green) : inactiveColor);
        if (chipTransfer != null) {
            chipTransfer.setTextColor("transfer".equals(selectedType) ? androidx.core.content.ContextCompat.getColor(requireContext(), R.color.transfer_blue) : inactiveColor);
        }
    }

    private void applyFilters() {
        List<Transaction> filtered = new ArrayList<>();
        java.util.Map<String, String> catNameMap = new java.util.HashMap<>();
        for (Category c : allCategories) catNameMap.put(c.getId(), c.getName().toLowerCase());

        java.util.Map<String, String> walletNameMap = new java.util.HashMap<>();
        for (Wallet w : allWallets) walletNameMap.put(w.getId(), w.getName().toLowerCase());

        for (Transaction t : allTransactions) {
            // Type filter
            if (!"all".equals(selectedType) && !t.getType().equals(selectedType)) continue;

            // Wallet filter: for transfers, match either source wallet or target wallet
            if (!"all".equals(selectedWalletId)) {
                boolean matchSource = selectedWalletId.equals(t.getWalletId());
                boolean matchTarget = "transfer".equals(t.getType()) && selectedWalletId.equals(t.getTargetWalletId());
                if (!matchSource && !matchTarget) continue;
            }

            // Category filter: transfers do not belong to categories
            if (!"all".equals(selectedCategoryId)) {
                if ("transfer".equals(t.getType()) || !selectedCategoryId.equals(t.getCategoryId())) continue;
            }

            // Search query filter
            if (!searchQuery.isEmpty()) {
                String note = t.getNote() != null ? t.getNote().toLowerCase() : "";
                String cat = catNameMap.containsKey(t.getCategoryId()) ? catNameMap.get(t.getCategoryId()) : "";
                String srcW = walletNameMap.containsKey(t.getWalletId()) ? walletNameMap.get(t.getWalletId()) : "";
                String tgtW = ("transfer".equals(t.getType()) && walletNameMap.containsKey(t.getTargetWalletId())) ? walletNameMap.get(t.getTargetWalletId()) : "";
                String amt = String.valueOf((long) t.getAmount());
                boolean isTr = "transfer".equals(t.getType());

                boolean matchNote = note.contains(searchQuery);
                boolean matchCat = cat.contains(searchQuery);
                boolean matchSrcW = srcW.contains(searchQuery);
                boolean matchTgtW = tgtW.contains(searchQuery);
                boolean matchAmt = amt.contains(searchQuery);
                boolean matchTransfer = isTr && ("transfer".contains(searchQuery) || "transfer antar-dompet".contains(searchQuery));

                if (!matchNote && !matchCat && !matchSrcW && !matchTgtW && !matchAmt && !matchTransfer) {
                    continue;
                }
            }
            filtered.add(t);
        }

        adapter.setData(filtered, allCategories, allWallets);

        if (filtered.isEmpty()) {
            rvTransactions.setVisibility(View.GONE);
            llEmptyState.setVisibility(View.VISIBLE);
        } else {
            rvTransactions.setVisibility(View.VISIBLE);
            llEmptyState.setVisibility(View.GONE);
        }
    }

    private void exportCsv() {
        String csv = db.exportTransactionsToCSV();
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/csv");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Finora_Laporan_Transaksi.csv");
        sendIntent.putExtra(Intent.EXTRA_TEXT, csv);
        startActivity(Intent.createChooser(sendIntent, "Ekspor Transaksi CSV"));
        Toast.makeText(requireContext(), "Menyiapkan file ekspor CSV...", Toast.LENGTH_SHORT).show();
    }
}
