package com.dayspend.app.utils;

import com.dayspend.app.model.Transaction;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class StatisticsCalculator {
    private StatisticsCalculator() {
    }

    public static Summary calculate(List<Transaction> transactions, String startDate, String endDate) {
        if (startDate == null || endDate == null || startDate.compareTo(endDate) > 0) {
            throw new IllegalArgumentException("A valid inclusive date range is required");
        }

        long income = 0L;
        long expenses = 0L;
        Map<String, Long> expensesByCategory = new TreeMap<>();
        Map<String, MonthlyTotals> totalsByMonth = new TreeMap<>();

        for (Transaction transaction : transactions) {
            String date = transaction.getDate();
            if (date.compareTo(startDate) < 0 || date.compareTo(endDate) > 0) {
                continue;
            }

            String monthKey = date.substring(0, 7);
            MonthlyTotals month = totalsByMonth.get(monthKey);
            if (month == null) {
                month = new MonthlyTotals();
                totalsByMonth.put(monthKey, month);
            }
            if (Transaction.TYPE_INCOME.equals(transaction.getType())) {
                income += transaction.getAmount();
                month.income += transaction.getAmount();
            } else if (Transaction.TYPE_EXPENSE.equals(transaction.getType())) {
                expenses += transaction.getAmount();
                month.expenses += transaction.getAmount();
                Long categoryTotal = expensesByCategory.get(transaction.getCategory());
                expensesByCategory.put(transaction.getCategory(),
                        (categoryTotal == null ? 0L : categoryTotal) + transaction.getAmount());
            }
        }

        return new Summary(income, expenses, expensesByCategory, totalsByMonth);
    }

    public static final class Summary {
        private final long income;
        private final long expenses;
        private final Map<String, Long> expensesByCategory;
        private final Map<String, MonthlyTotals> totalsByMonth;

        private Summary(long income, long expenses, Map<String, Long> expensesByCategory,
                        Map<String, MonthlyTotals> totalsByMonth) {
            this.income = income;
            this.expenses = expenses;
            this.expensesByCategory = Collections.unmodifiableMap(
                    new LinkedHashMap<>(expensesByCategory));
            this.totalsByMonth = Collections.unmodifiableMap(
                    new LinkedHashMap<>(totalsByMonth));
        }

        public long getIncome() {
            return income;
        }

        public long getExpenses() {
            return expenses;
        }

        public long getNetBalance() {
            return income - expenses;
        }

        public Map<String, Long> getExpensesByCategory() {
            return expensesByCategory;
        }

        public Map<String, MonthlyTotals> getTotalsByMonth() {
            return totalsByMonth;
        }
    }

    public static final class MonthlyTotals {
        private long income;
        private long expenses;

        public long getIncome() {
            return income;
        }

        public long getExpenses() {
            return expenses;
        }
    }
}
