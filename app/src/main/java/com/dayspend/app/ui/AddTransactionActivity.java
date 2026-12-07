package com.dayspend.app.ui;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.dayspend.app.R;
import com.dayspend.app.database.DatabaseHelper;
import com.dayspend.app.model.Transaction;
import com.dayspend.app.utils.CategoryUtils;
import com.dayspend.app.utils.CurrencyUtils;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AddTransactionActivity extends AppCompatActivity {
    public static final String EXTRA_TRANSACTION_ID = "com.dayspend.app.extra.TRANSACTION_ID";
    private static final String TAG = "AddTransactionActivity";

    private TextInputLayout amountInputLayout;
    private TextInputLayout dateInputLayout;
    private EditText amountInput;
    private EditText descriptionInput;
    private EditText dateInput;
    private RadioGroup transactionTypeGroup;
    private Spinner categorySpinner;
    private TextView transactionDateHelp;
    private long transactionId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_add_transaction);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.add_transaction_root),
                (view, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(systemBars.left, systemBars.top,
                            systemBars.right, systemBars.bottom);
                    return insets;
                });

        amountInputLayout = findViewById(R.id.amount_input_layout);
        dateInputLayout = findViewById(R.id.date_input_layout);
        amountInput = findViewById(R.id.amount_input);
        descriptionInput = findViewById(R.id.description_input);
        dateInput = findViewById(R.id.date_input);
        transactionTypeGroup = findViewById(R.id.transaction_type_group);
        categorySpinner = findViewById(R.id.category_spinner);
        transactionDateHelp = findViewById(R.id.transaction_date_help);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, R.layout.spinner_category_item, CategoryUtils.getCategoryNames(this));
        categoryAdapter.setDropDownViewResource(R.layout.spinner_category_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);
        dateInput.setText(getCurrentIsoDate());
        amountInputLayout.setHint(getString(R.string.amount_in_currency,
                CurrencyUtils.getCurrencyDisplayName(this)));

        Button saveButton = findViewById(R.id.save_transaction_button);
        Button cancelButton = findViewById(R.id.cancel_transaction_button);
        saveButton.setOnClickListener(view -> saveTransaction());
        cancelButton.setOnClickListener(view -> finish());

        transactionId = getIntent().getLongExtra(EXTRA_TRANSACTION_ID, 0L);
        if (transactionId > 0L) {
            loadTransactionForEditing();
        }
    }

    private void loadTransactionForEditing() {
        DatabaseHelper databaseHelper = new DatabaseHelper(getApplicationContext());
        try {
            Transaction transaction = databaseHelper.getTransaction(transactionId);
            if (transaction == null) {
                Toast.makeText(this, R.string.transaction_not_found, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            ((TextView) findViewById(R.id.transaction_form_title)).setText(R.string.edit_transaction);
            transactionDateHelp.setVisibility(View.GONE);
            amountInput.setText(String.valueOf(transaction.getAmount()));
            descriptionInput.setText(transaction.getDescription());
            dateInput.setText(transaction.getDate());
            transactionTypeGroup.check(Transaction.TYPE_EXPENSE.equals(transaction.getType())
                    ? R.id.radio_expense
                    : R.id.radio_income);
            selectCategory(transaction.getCategory());
        } catch (SQLiteException exception) {
            Log.e(TAG, "Unable to load transaction for editing", exception);
            Toast.makeText(this, R.string.transactions_load_error, Toast.LENGTH_LONG).show();
            finish();
        } finally {
            databaseHelper.close();
        }
    }

    private void selectCategory(String categoryId) {
        String[] categoryIds = CategoryUtils.getCategoryIds();
        for (int position = 0; position < categoryIds.length; position++) {
            if (categoryIds[position].equals(categoryId)) {
                categorySpinner.setSelection(position);
                return;
            }
        }
    }

    private void saveTransaction() {
        amountInputLayout.setError(null);
        dateInputLayout.setError(null);

        String amountText = amountInput.getText() == null
                ? ""
                : amountInput.getText().toString().trim();
        long amount;
        try {
            amount = Long.parseLong(amountText);
        } catch (NumberFormatException exception) {
            amountInputLayout.setError(getString(R.string.amount_required));
            return;
        }
        if (amount <= 0L) {
            amountInputLayout.setError(getString(R.string.amount_required));
            return;
        }

        String type = transactionTypeGroup.getCheckedRadioButtonId() == R.id.radio_expense
                ? Transaction.TYPE_EXPENSE
                : Transaction.TYPE_INCOME;
        String[] categoryIds = CategoryUtils.getCategoryIds();
        String category = categoryIds[categorySpinner.getSelectedItemPosition()];
        String description = descriptionInput.getText() == null
                ? null
                : descriptionInput.getText().toString().trim();
        if (description != null && description.isEmpty()) {
            description = null;
        }

        Transaction transaction;
        try {
            String date = dateInput.getText() == null ? "" : dateInput.getText().toString().trim();
            transaction = transactionId > 0L
                    ? new Transaction(transactionId, type, amount, category, description, date)
                    : new Transaction(type, amount, category, description, date);
        } catch (IllegalArgumentException exception) {
            dateInputLayout.setError(getString(R.string.date_invalid));
            return;
        }

        DatabaseHelper databaseHelper = new DatabaseHelper(getApplicationContext());
        try {
            if (transactionId > 0L) {
                if (databaseHelper.updateTransaction(transaction) == 0) {
                    Toast.makeText(this, R.string.transaction_not_found, Toast.LENGTH_SHORT).show();
                    return;
                }
            } else {
                databaseHelper.insertTransaction(transaction);
            }
            Toast.makeText(this, R.string.transaction_saved, Toast.LENGTH_SHORT).show();
            finish();
        } catch (SQLiteException exception) {
            Log.e(TAG, "Unable to save transaction to SQLite", exception);
            Toast.makeText(this, R.string.transaction_save_failed, Toast.LENGTH_LONG).show();
        } finally {
            databaseHelper.close();
        }
    }

    private String getCurrentIsoDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
    }
}
