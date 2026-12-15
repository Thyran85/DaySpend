package com.dayspend.app.model;

import java.util.List;

public final class BudgetProgress {
    public enum State {
        WITHIN_LIMIT,
        APPROACHING_LIMIT,
        EXCEEDED
    }

    private final MonthlyBudget budget;
    private final long spentAmount;
    private final long remainingAmount;
    private final double usagePercentage;
    private final State state;

    public BudgetProgress(MonthlyBudget budget, long spentAmount) {
        if (budget == null) {
            throw new IllegalArgumentException("Budget cannot be null");
        }
        if (spentAmount < 0L) {
            throw new IllegalArgumentException("Spent amount cannot be negative");
        }

        this.budget = budget;
        this.spentAmount = spentAmount;
        this.remainingAmount = budget.getAmount() - spentAmount;
        this.usagePercentage = spentAmount * 100d / budget.getAmount();
        if (usagePercentage >= 100d) {
            state = State.EXCEEDED;
        } else if (usagePercentage >= 80d) {
            state = State.APPROACHING_LIMIT;
        } else {
            state = State.WITHIN_LIMIT;
        }
    }

    public MonthlyBudget getBudget() {
        return budget;
    }

    public long getBudgetAmount() {
        return budget.getAmount();
    }

    public long getSpentAmount() {
        return spentAmount;
    }

    public long getRemainingAmount() {
        return remainingAmount;
    }

    public double getUsagePercentage() {
        return usagePercentage;
    }

    public State getState() {
        return state;
    }

    public static Summary summarize(List<BudgetProgress> progressList) {
        long totalBudget = 0L;
        long totalSpent = 0L;
        long totalRemaining = 0L;
        for (BudgetProgress progress : progressList) {
            totalBudget += progress.getBudgetAmount();
            totalSpent += progress.getSpentAmount();
            totalRemaining += progress.getRemainingAmount();
        }
        return new Summary(totalBudget, totalSpent, totalRemaining);
    }

    public static final class Summary {
        private final long totalBudget;
        private final long totalSpent;
        private final long totalRemaining;

        private Summary(long totalBudget, long totalSpent, long totalRemaining) {
            this.totalBudget = totalBudget;
            this.totalSpent = totalSpent;
            this.totalRemaining = totalRemaining;
        }

        public long getTotalBudget() {
            return totalBudget;
        }

        public long getTotalSpent() {
            return totalSpent;
        }

        public long getTotalRemaining() {
            return totalRemaining;
        }
    }
}
