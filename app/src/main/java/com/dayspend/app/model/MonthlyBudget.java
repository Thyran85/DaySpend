package com.dayspend.app.model;

import java.util.regex.Pattern;

public final class MonthlyBudget {
    private static final Pattern MONTH_PATTERN =
            Pattern.compile("[0-9]{4}-(0[1-9]|1[0-2])");

    private final String category;
    private final String month;
    private final long amount;

    public MonthlyBudget(String category, String month, long amount) {
        validateCategory(category);
        validateMonth(month);
        if (amount <= 0L) {
            throw new IllegalArgumentException("Budget amount must be greater than zero");
        }

        this.category = category;
        this.month = month;
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public String getMonth() {
        return month;
    }

    public long getAmount() {
        return amount;
    }

    public static void validateCategory(String category) {
        if (Transaction.CATEGORY_SALARY.equals(category)) {
            throw new IllegalArgumentException("Salary cannot have a budget");
        }
        if (!Transaction.CATEGORY_FOOD.equals(category)
                && !Transaction.CATEGORY_TRANSPORT.equals(category)
                && !Transaction.CATEGORY_HOUSING.equals(category)
                && !Transaction.CATEGORY_HEALTH.equals(category)
                && !Transaction.CATEGORY_EDUCATION.equals(category)
                && !Transaction.CATEGORY_LEISURE.equals(category)
                && !Transaction.CATEGORY_ACTIVITIES.equals(category)
                && !Transaction.CATEGORY_OTHER.equals(category)) {
            throw new IllegalArgumentException("Unknown budget category");
        }
    }

    public static void validateMonth(String month) {
        if (month == null || !MONTH_PATTERN.matcher(month).matches()) {
            throw new IllegalArgumentException("Month must use yyyy-MM format");
        }
    }
}
