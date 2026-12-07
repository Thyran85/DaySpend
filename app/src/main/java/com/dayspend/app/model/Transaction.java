package com.dayspend.app.model;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class Transaction {
    public static final String TYPE_INCOME = "INCOME";
    public static final String TYPE_EXPENSE = "EXPENSE";

    public static final String CATEGORY_FOOD = "FOOD";
    public static final String CATEGORY_TRANSPORT = "TRANSPORT";
    public static final String CATEGORY_HOUSING = "HOUSING";
    public static final String CATEGORY_HEALTH = "HEALTH";
    public static final String CATEGORY_EDUCATION = "EDUCATION";
    public static final String CATEGORY_LEISURE = "LEISURE";
    public static final String CATEGORY_SALARY = "SALARY";
    public static final String CATEGORY_ACTIVITIES = "ACTIVITIES";
    public static final String CATEGORY_OTHER = "OTHER";

    private final long id;
    private final String type;
    private final long amount;
    private final String category;
    private final String description;
    private final String date;

    public Transaction(String type, long amount, String category, String description, String date) {
        this(0L, type, amount, category, description, date);
    }

    public Transaction(long id, String type, long amount, String category,
                       String description, String date) {
        if (id < 0L) {
            throw new IllegalArgumentException("Transaction id cannot be negative");
        }
        if (!TYPE_INCOME.equals(type) && !TYPE_EXPENSE.equals(type)) {
            throw new IllegalArgumentException("Transaction type must be INCOME or EXPENSE");
        }
        if (amount < 0L) {
            throw new IllegalArgumentException("Transaction amount cannot be negative");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Transaction category cannot be empty");
        }
        if (!isIsoDate(date)) {
            throw new IllegalArgumentException("Transaction date must use yyyy-MM-dd format");
        }

        this.id = id;
        this.type = type;
        this.amount = amount;
        this.category = category;
        this.description = description;
        this.date = date;
    }

    public long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public long getAmount() {
        return amount;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getDate() {
        return date;
    }

    private static boolean isIsoDate(String value) {
        if (value == null) {
            return false;
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        dateFormat.setLenient(false);
        dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
        ParsePosition position = new ParsePosition(0);
        Date parsedDate = dateFormat.parse(value, position);
        return parsedDate != null
                && position.getIndex() == value.length()
                && value.equals(dateFormat.format(parsedDate));
    }
}
