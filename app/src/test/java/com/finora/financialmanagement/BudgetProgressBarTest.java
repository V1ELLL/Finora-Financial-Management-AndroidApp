package com.finora.financialmanagement;

import static org.junit.Assert.assertEquals;

import com.finora.financialmanagement.models.Budget;
import com.finora.financialmanagement.models.BudgetAnalysis;
import com.finora.financialmanagement.models.Category;
import com.finora.financialmanagement.models.Transaction;
import com.finora.financialmanagement.utils.FinanceUtils;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BudgetProgressBarTest {

    private BudgetAnalysis runBudgetScenario(double limit, double spentAmount) {
        String month = "2026-11";
        Category cat = new Category("cat_test", "Makanan", "expense", "Utensils", "#DC2626");
        Budget b = new Budget("b_1", "cat_test", limit, month);

        List<Transaction> transactions = new ArrayList<>();
        if (spentAmount > 0) {
            transactions.add(new Transaction("tx_test", "expense", spentAmount, "cat_test", "w_1", month + "-15", "12:00", "Belanja", 1));
        }

        List<BudgetAnalysis> result = FinanceUtils.analyzeBudgets(
                Collections.singletonList(b),
                Collections.singletonList(cat),
                transactions,
                month
        );

        return result.get(0);
    }

    public static int calculateVisualBarWidth(int percentage) {
        return Math.min(Math.max(percentage, 0), 100);
    }

    @Test
    public void testCase1_40k_spent_6k() {
        // Anggaran Rp40.000, terpakai Rp6.000 -> 15%, bar 15%
        BudgetAnalysis ba = runBudgetScenario(40000.0, 6000.0);
        assertEquals(15, ba.getPercentage());
        assertEquals(15, calculateVisualBarWidth(ba.getPercentage()));
        assertEquals("aman", ba.getStatus());
        assertEquals(34000.0, ba.getRemaining(), 0.001);
    }

    @Test
    public void testCase2_160k_spent_71k() {
        // Anggaran Rp160.000, terpakai Rp71.000 -> 44%, bar 44%
        BudgetAnalysis ba = runBudgetScenario(160000.0, 71000.0);
        assertEquals(44, ba.getPercentage());
        assertEquals(44, calculateVisualBarWidth(ba.getPercentage()));
        assertEquals("aman", ba.getStatus());
        assertEquals(89000.0, ba.getRemaining(), 0.001);
    }

    @Test
    public void testCase3_40k_spent_40k() {
        // Anggaran Rp40.000, terpakai Rp40.000 -> 100%, bar penuh
        BudgetAnalysis ba = runBudgetScenario(40000.0, 40000.0);
        assertEquals(100, ba.getPercentage());
        assertEquals(100, calculateVisualBarWidth(ba.getPercentage()));
        assertEquals("batas", ba.getStatus());
        assertEquals(0.0, ba.getRemaining(), 0.001);
    }

    @Test
    public void testCase4_40k_spent_97k() {
        // Anggaran Rp40.000, terpakai Rp97.000 -> 242%, bar penuh (100) berwarna merah
        BudgetAnalysis ba = runBudgetScenario(40000.0, 97000.0);
        assertEquals(242, ba.getPercentage());
        assertEquals(100, calculateVisualBarWidth(ba.getPercentage()));
        assertEquals("overbudget", ba.getStatus());
        assertEquals(0.0, ba.getRemaining(), 0.001);
    }

    @Test
    public void testCase5_100k_spent_0() {
        // Anggaran Rp100.000, terpakai Rp0 -> 0%, bar kosong
        BudgetAnalysis ba = runBudgetScenario(100000.0, 0.0);
        assertEquals(0, ba.getPercentage());
        assertEquals(0, calculateVisualBarWidth(ba.getPercentage()));
        assertEquals("aman", ba.getStatus());
        assertEquals(100000.0, ba.getRemaining(), 0.001);
    }

    @Test
    public void testZeroBudgetDivisionProtection() {
        // Anggaran Rp0 -> tidak crash pembagian dengan nol
        BudgetAnalysis ba = runBudgetScenario(0.0, 0.0);
        assertEquals(0, ba.getPercentage());
        assertEquals(0, calculateVisualBarWidth(ba.getPercentage()));
        assertEquals("aman", ba.getStatus());
    }

    @Test
    public void testVisualProgressClampingTable() {
        // Verifikasi tabel ketentuan user:
        // 0% -> 0
        // 15% -> 15
        // 44% -> 44
        // 75% -> 75
        // 100% -> 100
        // 150% -> 100
        // 242% -> 100
        assertEquals(0, calculateVisualBarWidth(0));
        assertEquals(15, calculateVisualBarWidth(15));
        assertEquals(44, calculateVisualBarWidth(44));
        assertEquals(75, calculateVisualBarWidth(75));
        assertEquals(100, calculateVisualBarWidth(100));
        assertEquals(100, calculateVisualBarWidth(150));
        assertEquals(100, calculateVisualBarWidth(242));
    }
}
