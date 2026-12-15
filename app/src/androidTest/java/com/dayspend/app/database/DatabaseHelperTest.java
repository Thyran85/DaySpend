package com.dayspend.app.database;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.dayspend.app.model.Transaction;
import com.dayspend.app.model.MonthlyBudget;
import com.dayspend.app.model.BudgetProgress;
import com.dayspend.app.utils.AppPreferences;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

@RunWith(AndroidJUnit4.class)
public class DatabaseHelperTest {
    private Context context;
    private DatabaseHelper databaseHelper;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(DatabaseHelper.DATABASE_NAME);
        databaseHelper = new DatabaseHelper(context);
    }

    @After
    public void tearDown() {
        databaseHelper.close();
        context.deleteDatabase(DatabaseHelper.DATABASE_NAME);
    }

    @Test
    public void insertReadUpdateAndDeleteTransaction() {
        Transaction income = new Transaction(
                Transaction.TYPE_INCOME, 1_000_000L, "Salaire", "Paie", "2026-12-01");
        long id = databaseHelper.insertTransaction(income);

        Transaction inserted = databaseHelper.getTransaction(id);
        assertNotNull(inserted);
        assertEquals(id, inserted.getId());
        assertEquals(Transaction.TYPE_INCOME, inserted.getType());
        assertEquals(1_000_000L, inserted.getAmount());
        assertEquals("Salaire", inserted.getCategory());

        Transaction updated = new Transaction(
                id, Transaction.TYPE_EXPENSE, 12_000L, "Transport", "Bus", "2026-12-02");
        assertEquals(1, databaseHelper.updateTransaction(updated));
        assertEquals(Transaction.TYPE_EXPENSE, databaseHelper.getTransaction(id).getType());

        List<Transaction> allTransactions = databaseHelper.getAllTransactions();
        assertEquals(1, allTransactions.size());
        assertEquals(id, allTransactions.get(0).getId());

        assertEquals(1, databaseHelper.deleteTransaction(id));
        assertNull(databaseHelper.getTransaction(id));
    }

    @Test
    public void resetDeletesAllTransactionsAndZerosTotals() {
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_INCOME, 75_000L, Transaction.CATEGORY_SALARY, null, "2026-12-01"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 12_000L, Transaction.CATEGORY_FOOD, null, "2026-12-02"));

        assertEquals(2, databaseHelper.deleteAllTransactions());
        assertEquals(0, databaseHelper.getAllTransactions().size());
        assertEquals(0L, databaseHelper.getTotalIncome());
        assertEquals(0L, databaseHelper.getTotalExpenses());
    }

    @Test
    public void changingDisplayCurrencyDoesNotChangeStoredAmount() {
        String previousCurrency = AppPreferences.getCurrencyCode(context);
        try {
            long id = databaseHelper.insertTransaction(new Transaction(
                    Transaction.TYPE_EXPENSE, 12_345L, Transaction.CATEGORY_FOOD,
                    null, "2026-12-02"));
            AppPreferences.setCurrencyCode(context, AppPreferences.CURRENCY_EUR);
            assertEquals(12_345L, databaseHelper.getTransaction(id).getAmount());
        } finally {
            AppPreferences.setCurrencyCode(context, previousCurrency);
        }
    }

    @Test
    public void totalsIncludeIncomeAndExpensesAndBalance() {
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_INCOME, 1_000_000L, "Salaire", null, "2026-12-01"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 250_000L, "Logement", null, "2026-12-02"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 50_000L, "Nourriture", null, "2026-12-03"));

        assertEquals(1_000_000L, databaseHelper.getTotalIncome());
        assertEquals(300_000L, databaseHelper.getTotalExpenses());
        assertEquals(700_000L, databaseHelper.getBalance());
        assertEquals(2, databaseHelper.getRecentTransactions(2).size());
    }

    @Test
    public void monthlyBudgetCrudUsesOneRowPerCategoryAndMonth() {
        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2026-12", 200_000L);
        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2026-12", 250_000L);
        databaseHelper.upsertBudget(Transaction.CATEGORY_TRANSPORT, "2026-12", 80_000L);
        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2027-01", 300_000L);

        MonthlyBudget foodBudget = databaseHelper.getBudget(Transaction.CATEGORY_FOOD, "2026-12");
        assertNotNull(foodBudget);
        assertEquals(250_000L, foodBudget.getAmount());
        assertEquals(2, databaseHelper.getBudgetsForMonth("2026-12").size());
        assertEquals(1, databaseHelper.deleteBudget(Transaction.CATEGORY_FOOD, "2026-12"));
        assertNull(databaseHelper.getBudget(Transaction.CATEGORY_FOOD, "2026-12"));
    }

    @Test
    public void monthlyExpenseTotalIncludesStartAndExcludesNextMonth() {
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 10_000L, Transaction.CATEGORY_FOOD,
                null, "2026-02-01"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 20_000L, Transaction.CATEGORY_FOOD,
                null, "2026-02-28"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 30_000L, Transaction.CATEGORY_FOOD,
                null, "2026-03-01"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_INCOME, 40_000L, Transaction.CATEGORY_FOOD,
                null, "2026-02-15"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 50_000L, Transaction.CATEGORY_TRANSPORT,
                null, "2026-02-15"));

        assertEquals(30_000L, databaseHelper.getExpenseTotalForCategoryAndMonth(
                Transaction.CATEGORY_FOOD, "2026-02"));
    }

    @Test
    public void budgetProgressIncludesOnlyExpensesFromSelectedMonthAndCategory() {
        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2026-02", 100_000L);
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 25_000L, Transaction.CATEGORY_FOOD,
                null, "2026-02-01"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 10_000L, Transaction.CATEGORY_FOOD,
                null, "2026-02-28"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 80_000L, Transaction.CATEGORY_FOOD,
                null, "2026-03-01"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_INCOME, 70_000L, Transaction.CATEGORY_FOOD,
                null, "2026-02-15"));
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 60_000L, Transaction.CATEGORY_TRANSPORT,
                null, "2026-02-15"));

        List<BudgetProgress> progress = databaseHelper.getBudgetProgressForMonth("2026-02");

        assertEquals(1, progress.size());
        assertEquals(35_000L, progress.get(0).getSpentAmount());
        assertEquals(35d, progress.get(0).getUsagePercentage(), 0d);
    }

    @Test
    public void budgetWithoutTransactionsIsIncludedWithZeroProgress() {
        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2026-02", 100_000L);

        List<BudgetProgress> progress = databaseHelper.getBudgetProgressForMonth("2026-02");

        assertEquals(1, progress.size());
        assertEquals(0L, progress.get(0).getSpentAmount());
        assertEquals(0d, progress.get(0).getUsagePercentage(), 0d);
    }

    @Test
    public void deletingAllTransactionsDoesNotDeleteBudgets() {
        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2026-12", 200_000L);
        databaseHelper.insertTransaction(new Transaction(
                Transaction.TYPE_EXPENSE, 15_000L, Transaction.CATEGORY_FOOD,
                null, "2026-12-10"));

        databaseHelper.deleteAllTransactions();

        assertNotNull(databaseHelper.getBudget(Transaction.CATEGORY_FOOD, "2026-12"));
        assertEquals(0L, databaseHelper.getExpenseTotalForCategoryAndMonth(
                Transaction.CATEGORY_FOOD, "2026-12"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void budgetRejectsZeroAmount() {
        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2026-12", 0L);
    }

    @Test(expected = IllegalArgumentException.class)
    public void budgetRejectsNegativeAmount() {
        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2026-12", -1L);
    }

    @Test(expected = IllegalArgumentException.class)
    public void budgetRejectsSalaryCategory() {
        databaseHelper.upsertBudget(Transaction.CATEGORY_SALARY, "2026-12", 1L);
    }

    @Test
    public void upgradingVersionOnePreservesTransactionsAndCreatesBudgetSchema() {
        databaseHelper.close();
        context.deleteDatabase(DatabaseHelper.DATABASE_NAME);

        LegacyVersionOneDatabase legacyDatabase = new LegacyVersionOneDatabase(context);
        SQLiteDatabase legacyDb = legacyDatabase.getWritableDatabase();
        ContentValues transaction = new ContentValues();
        transaction.put("type", Transaction.TYPE_EXPENSE);
        transaction.put("amount", 42_000L);
        transaction.put("category", Transaction.CATEGORY_FOOD);
        transaction.put("description", "Existing transaction");
        transaction.put("date", "2026-12-10");
        long transactionId = legacyDb.insertOrThrow("transactions", null, transaction);
        legacyDatabase.close();

        databaseHelper = new DatabaseHelper(context);
        List<Transaction> migratedTransactions = databaseHelper.getAllTransactions();
        assertEquals(1, migratedTransactions.size());
        assertEquals(transactionId, migratedTransactions.get(0).getId());
        assertEquals(42_000L, migratedTransactions.get(0).getAmount());
        assertEquals(2, databaseHelper.getReadableDatabase().getVersion());
        try (Cursor cursor = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'index' "
                        + "AND name = 'idx_transactions_expense_category_date'",
                null)) {
            assertEquals(1, cursor.getCount());
        }

        databaseHelper.upsertBudget(Transaction.CATEGORY_FOOD, "2026-12", 100_000L);
        assertNotNull(databaseHelper.getBudget(Transaction.CATEGORY_FOOD, "2026-12"));
    }

    private static final class LegacyVersionOneDatabase extends SQLiteOpenHelper {
        private LegacyVersionOneDatabase(Context context) {
            super(context, DatabaseHelper.DATABASE_NAME, null, 1);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE transactions ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "type TEXT NOT NULL, "
                    + "amount INTEGER NOT NULL, "
                    + "category TEXT NOT NULL, "
                    + "description TEXT, "
                    + "date TEXT NOT NULL"
                    + ")");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        }
    }
}
