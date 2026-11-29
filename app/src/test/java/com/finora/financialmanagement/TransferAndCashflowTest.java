package com.finora.financialmanagement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.finora.financialmanagement.models.Transaction;
import com.finora.financialmanagement.utils.CategoryIconHelper;
import com.finora.financialmanagement.utils.CurrencyUtils;
import com.finora.financialmanagement.utils.FinanceUtils;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class TransferAndCashflowTest {

    @Test
    public void testTransferDoesNotAffectCashflow() {
        List<Transaction> transactions = new ArrayList<>();
        // Income 1.000.000
        transactions.add(new Transaction("tx_1", "income", 1000000, "cat_salary", "w_bank", "2026-11-01", "10:00", "Gaji", 1));
        // Expense 300.000
        transactions.add(new Transaction("tx_2", "expense", 300000, "cat_food", "w_cash", "2026-11-02", "12:00", "Makan Siang", 2));
        // Transfer 250.000 from Bank to Cash
        transactions.add(new Transaction("tx_3", "transfer", 250000, null, "w_bank", "w_cash", "2026-11-03", "14:00", "Tarik Tunai", 3));

        FinanceUtils.Cashflow cf = FinanceUtils.calculateCashflow(transactions, "2026-11-01", "2026-11-30");

        // Income should be exactly 1.000.000
        assertEquals(1000000.0, cf.income, 0.001);
        // Expense should be exactly 300.000
        assertEquals(300000.0, cf.expense, 0.001);
        // Net should be income - expense = 700.000 (Transfer must not alter net!)
        assertEquals(700000.0, cf.net, 0.001);
    }

    @Test
    public void testCategoryIconHelperResolvesTransferAndCategories() {
        int transferIcon = CategoryIconHelper.getCategoryIconRes(null, null, "transfer");
        assertEquals(R.drawable.ic_transfer, transferIcon);

        int foodIcon = CategoryIconHelper.getCategoryIconRes(null, "cat_food", "expense");
        assertEquals(R.drawable.ic_cat_food, foodIcon);

        int bankWalletIcon = CategoryIconHelper.getWalletIconRes("bank");
        assertEquals(R.drawable.ic_bank, bankWalletIcon);

        int ewalletIcon = CategoryIconHelper.getWalletIconRes("ewallet");
        assertEquals(R.drawable.ic_phone, ewalletIcon);
    }

    @Test
    public void testCurrencyFormatting() {
        String formatted = CurrencyUtils.formatRupiah(500000);
        assertEquals("Rp500.000", formatted);

        String formattedWithPlus = CurrencyUtils.formatRupiah(500000, true);
        assertEquals("+Rp500.000", formattedWithPlus);

        String formattedNegative = CurrencyUtils.formatRupiah(-150000, false);
        assertEquals("-Rp150.000", formattedNegative);
    }
}
