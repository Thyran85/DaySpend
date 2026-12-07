package com.dayspend.app.utils;

import com.dayspend.app.model.Transaction;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class StatisticsCalculatorTest {
    @Test
    public void calculatesInclusiveDateRangeAndMonthlyCategoryTotals() {
        Transaction[] transactions = {
                transaction(Transaction.TYPE_INCOME, 5000L, Transaction.CATEGORY_SALARY, "2026-03-31"),
                transaction(Transaction.TYPE_EXPENSE, 750L, Transaction.CATEGORY_FOOD, "2026-03-01"),
                transaction(Transaction.TYPE_EXPENSE, 450L, Transaction.CATEGORY_TRANSPORT, "2026-03-15"),
                transaction(Transaction.TYPE_INCOME, 9000L, Transaction.CATEGORY_SALARY, "2026-02-28"),
                transaction(Transaction.TYPE_EXPENSE, 2000L, Transaction.CATEGORY_FOOD, "2026-04-01")
        };

        StatisticsCalculator.Summary summary = StatisticsCalculator.calculate(
                Arrays.asList(transactions), "2026-03-01", "2026-03-31");

        assertEquals(5000L, summary.getIncome());
        assertEquals(1200L, summary.getExpenses());
        assertEquals(3800L, summary.getNetBalance());
        assertEquals(Long.valueOf(750L), summary.getExpensesByCategory().get(Transaction.CATEGORY_FOOD));
        assertEquals(Long.valueOf(450L), summary.getExpensesByCategory().get(Transaction.CATEGORY_TRANSPORT));
        assertEquals(1, summary.getTotalsByMonth().size());
        StatisticsCalculator.MonthlyTotals march = summary.getTotalsByMonth().get("2026-03");
        assertNotNull(march);
        assertEquals(5000L, march.getIncome());
        assertEquals(1200L, march.getExpenses());
    }

    @Test
    public void emptyPeriodReturnsZeroTotalsAndNoCategories() {
        StatisticsCalculator.Summary summary = StatisticsCalculator.calculate(
                Collections.emptyList(), "2026-01-01", "2026-12-31");

        assertEquals(0L, summary.getIncome());
        assertEquals(0L, summary.getExpenses());
        assertEquals(0L, summary.getNetBalance());
        assertTrue(summary.getExpensesByCategory().isEmpty());
        assertTrue(summary.getTotalsByMonth().isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsReversedDateRange() {
        StatisticsCalculator.calculate(Collections.emptyList(), "2026-04-01", "2026-03-31");
    }

    private static Transaction transaction(String type, long amount, String category, String date) {
        return new Transaction(type, amount, category, null, date);
    }
}
