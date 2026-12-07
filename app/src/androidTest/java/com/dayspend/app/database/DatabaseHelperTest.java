package com.dayspend.app.database;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.dayspend.app.model.Transaction;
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
}
