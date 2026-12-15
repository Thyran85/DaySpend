package com.dayspend.app.utils;

import com.dayspend.app.model.Transaction;
import com.dayspend.app.model.MonthlyBudget;
import com.dayspend.app.model.BudgetProgress;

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

    @Test
    public void budgetProgressAtZeroPercentIsWithinLimit() {
        BudgetProgress progress = budgetProgress(100L, 0L);

        assertEquals(0d, progress.getUsagePercentage(), 0d);
        assertEquals(100L, progress.getRemainingAmount());
        assertEquals(BudgetProgress.State.WITHIN_LIMIT, progress.getState());
    }

    @Test
    public void budgetProgressAtFiftyPercentIsWithinLimit() {
        BudgetProgress progress = budgetProgress(100L, 50L);

        assertEquals(50d, progress.getUsagePercentage(), 0d);
        assertEquals(50L, progress.getRemainingAmount());
        assertEquals(BudgetProgress.State.WITHIN_LIMIT, progress.getState());
    }

    @Test
    public void budgetProgressAtEightyPercentIsApproachingLimit() {
        BudgetProgress progress = budgetProgress(100L, 80L);

        assertEquals(80d, progress.getUsagePercentage(), 0d);
        assertEquals(BudgetProgress.State.APPROACHING_LIMIT, progress.getState());
    }

    @Test
    public void budgetProgressAtOneHundredPercentIsExceeded() {
        BudgetProgress progress = budgetProgress(100L, 100L);

        assertEquals(100d, progress.getUsagePercentage(), 0d);
        assertEquals(0L, progress.getRemainingAmount());
        assertEquals(BudgetProgress.State.EXCEEDED, progress.getState());
    }

    @Test
    public void budgetProgressKeepsActualPercentageWhenOverBudget() {
        BudgetProgress progress = budgetProgress(100L, 150L);

        assertEquals(150d, progress.getUsagePercentage(), 0d);
        assertEquals(-50L, progress.getRemainingAmount());
        assertEquals(BudgetProgress.State.EXCEEDED, progress.getState());
    }

    @Test
    public void categoryWithNoExpensesHasZeroProgress() {
        BudgetProgress progress = budgetProgress(250L, 0L);

        assertEquals(0L, progress.getSpentAmount());
        assertEquals(250L, progress.getRemainingAmount());
        assertEquals(0d, progress.getUsagePercentage(), 0d);
    }

    @Test
    public void budgetSummaryCanHaveNegativeRemainingTotal() {
        BudgetProgress.Summary summary = BudgetProgress.summarize(Arrays.asList(
                budgetProgress(100L, 120L),
                budgetProgress(100L, 90L)));

        assertEquals(200L, summary.getTotalBudget());
        assertEquals(210L, summary.getTotalSpent());
        assertEquals(-10L, summary.getTotalRemaining());
    }

    private static Transaction transaction(String type, long amount, String category, String date) {
        return new Transaction(type, amount, category, null, date);
    }

    private static BudgetProgress budgetProgress(long budgetAmount, long spentAmount) {
        MonthlyBudget budget = new MonthlyBudget(
                Transaction.CATEGORY_FOOD, "2026-03", budgetAmount);
        return new BudgetProgress(budget, spentAmount);
    }
}
