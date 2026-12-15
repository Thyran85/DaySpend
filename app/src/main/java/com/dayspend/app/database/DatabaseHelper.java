package com.dayspend.app.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.dayspend.app.model.Transaction;
import com.dayspend.app.model.MonthlyBudget;
import com.dayspend.app.model.BudgetProgress;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "dayspend.db";
    public static final int DATABASE_VERSION = 2;

    private static final String TABLE_TRANSACTIONS = "transactions";
    private static final String TABLE_MONTHLY_BUDGETS = "monthly_budgets";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TYPE = "type";
    private static final String COLUMN_AMOUNT = "amount";
    private static final String COLUMN_CATEGORY = "category";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_MONTH = "month";
    private static final String INDEX_EXPENSE_CATEGORY_DATE =
            "idx_transactions_expense_category_date";

    private static final String[] TRANSACTION_COLUMNS = {
            COLUMN_ID,
            COLUMN_TYPE,
            COLUMN_AMOUNT,
            COLUMN_CATEGORY,
            COLUMN_DESCRIPTION,
            COLUMN_DATE
    };

    public DatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTransactionsTable = "CREATE TABLE " + TABLE_TRANSACTIONS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TYPE + " TEXT NOT NULL, "
                + COLUMN_AMOUNT + " INTEGER NOT NULL, "
                + COLUMN_CATEGORY + " TEXT NOT NULL, "
                + COLUMN_DESCRIPTION + " TEXT, "
                + COLUMN_DATE + " TEXT NOT NULL"
                + ")";
        db.execSQL(createTransactionsTable);
        createMonthlyBudgetsTable(db);
        createExpenseCategoryDateIndex(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2 && newVersion >= 2) {
            createMonthlyBudgetsTable(db);
            createExpenseCategoryDateIndex(db);
        }
    }

    public long insertTransaction(Transaction transaction) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insertOrThrow(TABLE_TRANSACTIONS, null, toContentValues(transaction));
    }

    public Transaction getTransaction(long id) {
        requireValidId(id);
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_TRANSACTIONS,
                TRANSACTION_COLUMNS,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null
        )) {
            return cursor.moveToFirst() ? fromCursor(cursor) : null;
        }
    }

    public List<Transaction> getAllTransactions() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_TRANSACTIONS,
                TRANSACTION_COLUMNS,
                null,
                null,
                null,
                null,
                COLUMN_DATE + " DESC, " + COLUMN_ID + " DESC"
        )) {
            return readTransactions(cursor);
        }
    }

    public List<Transaction> getRecentTransactions(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be greater than zero");
        }

        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_TRANSACTIONS,
                TRANSACTION_COLUMNS,
                null,
                null,
                null,
                null,
                COLUMN_DATE + " DESC, " + COLUMN_ID + " DESC",
                String.valueOf(limit)
        )) {
            return readTransactions(cursor);
        }
    }

    public int updateTransaction(Transaction transaction) {
        requireValidId(transaction.getId());
        SQLiteDatabase db = getWritableDatabase();
        return db.update(
                TABLE_TRANSACTIONS,
                toContentValues(transaction),
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(transaction.getId())}
        );
    }

    public int deleteTransaction(long id) {
        requireValidId(id);
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_TRANSACTIONS, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public int deleteAllTransactions() {
        return getWritableDatabase().delete(TABLE_TRANSACTIONS, null, null);
    }

    public long upsertBudget(MonthlyBudget budget) {
        if (budget == null) {
            throw new IllegalArgumentException("Budget cannot be null");
        }
        ContentValues values = new ContentValues();
        values.put(COLUMN_CATEGORY, budget.getCategory());
        values.put(COLUMN_MONTH, budget.getMonth());
        values.put(COLUMN_AMOUNT, budget.getAmount());
        return getWritableDatabase().insertWithOnConflict(
                TABLE_MONTHLY_BUDGETS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public long upsertBudget(String category, String month, long amount) {
        return upsertBudget(new MonthlyBudget(category, month, amount));
    }

    public MonthlyBudget getBudget(String category, String month) {
        MonthlyBudget.validateCategory(category);
        MonthlyBudget.validateMonth(month);
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_MONTHLY_BUDGETS,
                new String[]{COLUMN_CATEGORY, COLUMN_MONTH, COLUMN_AMOUNT},
                COLUMN_CATEGORY + " = ? AND " + COLUMN_MONTH + " = ?",
                new String[]{category, month},
                null,
                null,
                null
        )) {
            return cursor.moveToFirst() ? monthlyBudgetFromCursor(cursor) : null;
        }
    }

    public List<MonthlyBudget> getBudgetsForMonth(String month) {
        MonthlyBudget.validateMonth(month);
        List<MonthlyBudget> budgets = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_MONTHLY_BUDGETS,
                new String[]{COLUMN_CATEGORY, COLUMN_MONTH, COLUMN_AMOUNT},
                COLUMN_MONTH + " = ?",
                new String[]{month},
                null,
                null,
                COLUMN_CATEGORY + " ASC"
        )) {
            while (cursor.moveToNext()) {
                budgets.add(monthlyBudgetFromCursor(cursor));
            }
        }
        return budgets;
    }

    public List<BudgetProgress> getBudgetProgressForMonth(String month) {
        MonthlyBudget.validateMonth(month);
        List<MonthlyBudget> budgets = getBudgetsForMonth(month);
        if (budgets.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, Long> expensesByCategory = new HashMap<>();
        String query = "SELECT " + COLUMN_CATEGORY + ", COALESCE(SUM(" + COLUMN_AMOUNT
                + "), 0) FROM " + TABLE_TRANSACTIONS + " WHERE " + COLUMN_TYPE + " = ? AND "
                + COLUMN_DATE + " >= ? AND " + COLUMN_DATE + " < ? GROUP BY " + COLUMN_CATEGORY;
        try (Cursor cursor = getReadableDatabase().rawQuery(query, new String[]{
                Transaction.TYPE_EXPENSE, month + "-01", getFirstDayOfNextMonth(month)
        })) {
            while (cursor.moveToNext()) {
                expensesByCategory.put(cursor.getString(0), cursor.getLong(1));
            }
        }

        List<BudgetProgress> progressList = new ArrayList<>(budgets.size());
        for (MonthlyBudget budget : budgets) {
            Long spentAmount = expensesByCategory.get(budget.getCategory());
            progressList.add(new BudgetProgress(budget, spentAmount == null ? 0L : spentAmount));
        }
        return progressList;
    }

    public int deleteBudget(String category, String month) {
        MonthlyBudget.validateCategory(category);
        MonthlyBudget.validateMonth(month);
        return getWritableDatabase().delete(
                TABLE_MONTHLY_BUDGETS,
                COLUMN_CATEGORY + " = ? AND " + COLUMN_MONTH + " = ?",
                new String[]{category, month});
    }

    public long getExpenseTotalForCategoryAndMonth(String category, String month) {
        MonthlyBudget.validateCategory(category);
        MonthlyBudget.validateMonth(month);
        String firstDay = month + "-01";
        String firstDayOfNextMonth = getFirstDayOfNextMonth(month);
        String query = "SELECT COALESCE(SUM(" + COLUMN_AMOUNT + "), 0) FROM "
                + TABLE_TRANSACTIONS + " WHERE " + COLUMN_TYPE + " = ? AND "
                + COLUMN_CATEGORY + " = ? AND " + COLUMN_DATE + " >= ? AND "
                + COLUMN_DATE + " < ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(query, new String[]{
                Transaction.TYPE_EXPENSE, category, firstDay, firstDayOfNextMonth
        })) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0L;
        }
    }

    public long getTotalIncome() {
        return getTotalForType(Transaction.TYPE_INCOME);
    }

    public long getTotalExpenses() {
        return getTotalForType(Transaction.TYPE_EXPENSE);
    }

    public long getBalance() {
        return getTotalIncome() - getTotalExpenses();
    }

    private long getTotalForType(String type) {
        String query = "SELECT COALESCE(SUM(" + COLUMN_AMOUNT + "), 0) FROM "
                + TABLE_TRANSACTIONS + " WHERE " + COLUMN_TYPE + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(query, new String[]{type})) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0L;
        }
    }

    private static ContentValues toContentValues(Transaction transaction) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_TYPE, transaction.getType());
        values.put(COLUMN_AMOUNT, transaction.getAmount());
        values.put(COLUMN_CATEGORY, transaction.getCategory());
        values.put(COLUMN_DESCRIPTION, transaction.getDescription());
        values.put(COLUMN_DATE, transaction.getDate());
        return values;
    }

    private static List<Transaction> readTransactions(Cursor cursor) {
        List<Transaction> transactions = new ArrayList<>();
        while (cursor.moveToNext()) {
            transactions.add(fromCursor(cursor));
        }
        return transactions;
    }

    private static Transaction fromCursor(Cursor cursor) {
        return new Transaction(
                cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TYPE)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE))
        );
    }

    private static MonthlyBudget monthlyBudgetFromCursor(Cursor cursor) {
        return new MonthlyBudget(
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)),
                cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MONTH)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT))
        );
    }

    private static void createMonthlyBudgetsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_MONTHLY_BUDGETS + " ("
                + COLUMN_CATEGORY + " TEXT NOT NULL CHECK ("
                + COLUMN_CATEGORY + " != '" + Transaction.CATEGORY_SALARY + "'), "
                + COLUMN_MONTH + " TEXT NOT NULL, "
                + COLUMN_AMOUNT + " INTEGER NOT NULL CHECK (" + COLUMN_AMOUNT + " > 0), "
                + "PRIMARY KEY (" + COLUMN_CATEGORY + ", " + COLUMN_MONTH + ")"
                + ")");
    }

    private static void createExpenseCategoryDateIndex(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX " + INDEX_EXPENSE_CATEGORY_DATE + " ON "
                + TABLE_TRANSACTIONS + " (" + COLUMN_TYPE + ", " + COLUMN_CATEGORY
                + ", " + COLUMN_DATE + ")");
    }

    private static String getFirstDayOfNextMonth(String month) {
        int year = Integer.parseInt(month.substring(0, 4));
        int monthNumber = Integer.parseInt(month.substring(5, 7));
        if (monthNumber == 12) {
            year++;
            monthNumber = 1;
        } else {
            monthNumber++;
        }
        return String.format(Locale.ROOT, "%04d-%02d-01", year, monthNumber);
    }

    private static void requireValidId(long id) {
        if (id <= 0L) {
            throw new IllegalArgumentException("Transaction id must be greater than zero");
        }
    }
}
