package com.dayspend.app.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.dayspend.app.model.Transaction;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "dayspend.db";
    public static final int DATABASE_VERSION = 1;

    private static final String TABLE_TRANSACTIONS = "transactions";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TYPE = "type";
    private static final String COLUMN_AMOUNT = "amount";
    private static final String COLUMN_CATEGORY = "category";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_DATE = "date";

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
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the initial schema; add migrations here when the schema changes.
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

    private static void requireValidId(long id) {
        if (id <= 0L) {
            throw new IllegalArgumentException("Transaction id must be greater than zero");
        }
    }
}
