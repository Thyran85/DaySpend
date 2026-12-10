package com.dayspend.app.ui;

import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.dayspend.app.R;
import com.dayspend.app.database.DatabaseHelper;
import com.dayspend.app.model.Transaction;
import com.dayspend.app.utils.CategoryUtils;
import com.dayspend.app.utils.CurrencyUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddTransactionActivity extends AppCompatActivity {
    public static final String EXTRA_TRANSACTION_ID = "com.dayspend.app.extra.TRANSACTION_ID";
    private static final String TAG = "AddTransactionActivity";
    private static final String ISO_DATE_PATTERN = "yyyy-MM-dd";

    private TextInputLayout amountInputLayout;
    private TextInputLayout dateInputLayout;
    private EditText amountInput;
    private EditText descriptionInput;
    private EditText dateInput;
    private MaterialButtonToggleGroup transactionTypeGroup;
    private ChipGroup categoryGroup;
    private TextView categoryError;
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
        categoryGroup = findViewById(R.id.category_group);
        categoryError = findViewById(R.id.category_error);
        transactionDateHelp = findViewById(R.id.transaction_date_help);

        createCategoryChips();
        dateInput.setText(formatIsoDate(Calendar.getInstance()));
        dateInput.setOnClickListener(view -> showDatePicker());
        dateInputLayout.setOnClickListener(view -> showDatePicker());
        amountInputLayout.setHint(getString(R.string.amount_in_currency,
                CurrencyUtils.getCurrencyDisplayName(this)));

        MaterialButton saveButton = findViewById(R.id.save_transaction_button);
        MaterialButton cancelButton = findViewById(R.id.cancel_transaction_button);
        saveButton.setOnClickListener(view -> saveTransaction());
        cancelButton.setOnClickListener(view -> finish());

        transactionId = getIntent().getLongExtra(EXTRA_TRANSACTION_ID, 0L);
        if (transactionId > 0L) {
            loadTransactionForEditing();
        }
    }

    private void createCategoryChips() {
        String[] categoryIds = CategoryUtils.getCategoryIds();
        String[] categoryNames = CategoryUtils.getCategoryNames(this);
        int selectedBackground = ContextCompat.getColor(this, R.color.primary_blue_light);
        int defaultBackground = ContextCompat.getColor(this, R.color.surface_subtle);
        int selectedStroke = ContextCompat.getColor(this, R.color.primary_blue);
        int defaultStroke = ContextCompat.getColor(this, R.color.divider);
        int iconTint = ContextCompat.getColor(this, R.color.text_secondary);
        ColorStateList backgrounds = new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, new int[]{}},
                new int[]{selectedBackground, defaultBackground});
        ColorStateList strokes = new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, new int[]{}},
                new int[]{selectedStroke, defaultStroke});

        for (int position = 0; position < categoryIds.length; position++) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setTag(categoryIds[position]);
            chip.setText(categoryNames[position]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            chip.setCheckable(true);
            chip.setChipIcon(ContextCompat.getDrawable(this,
                    CategoryUtils.getCategoryIcon(categoryIds[position])));
            chip.setChipIconVisible(true);
            chip.setChipIconTint(ColorStateList.valueOf(iconTint));
            chip.setChipBackgroundColor(backgrounds);
            chip.setChipStrokeColor(strokes);
            chip.setChipStrokeWidth(getResources().getDisplayMetrics().density);
            categoryGroup.addView(chip);
        }
        if (categoryGroup.getChildCount() > 0) {
            categoryGroup.check(categoryGroup.getChildAt(0).getId());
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
        for (int position = 0; position < categoryGroup.getChildCount(); position++) {
            View child = categoryGroup.getChildAt(position);
            if (child instanceof Chip && categoryId.equals(child.getTag())) {
                categoryGroup.check(child.getId());
                return;
            }
        }
    }

    private void showDatePicker() {
        Calendar selectedDate = parseDate(dateInput.getText() == null
                ? null : dateInput.getText().toString());
        DatePickerDialog datePicker = new DatePickerDialog(this,
                (picker, year, month, dayOfMonth) -> {
                    Calendar date = Calendar.getInstance();
                    date.set(year, month, dayOfMonth, 0, 0, 0);
                    date.set(Calendar.MILLISECOND, 0);
                    dateInput.setText(formatIsoDate(date));
                    dateInputLayout.setError(null);
                }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH));
        datePicker.show();
    }

    private Calendar parseDate(String value) {
        SimpleDateFormat formatter = new SimpleDateFormat(ISO_DATE_PATTERN, Locale.ROOT);
        formatter.setLenient(false);
        ParsePosition position = new ParsePosition(0);
        Date parsedDate = value == null ? null : formatter.parse(value, position);
        if (parsedDate == null || position.getIndex() != value.length()) {
            return Calendar.getInstance();
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(parsedDate);
        return calendar;
    }

    private void saveTransaction() {
        amountInputLayout.setError(null);
        dateInputLayout.setError(null);
        categoryError.setVisibility(View.GONE);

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

        int checkedCategoryId = categoryGroup.getCheckedChipId();
        View selectedChip = checkedCategoryId == View.NO_ID
                ? null : categoryGroup.findViewById(checkedCategoryId);
        if (selectedChip == null || !(selectedChip.getTag() instanceof String)) {
            categoryError.setVisibility(View.VISIBLE);
            return;
        }

        String type = transactionTypeGroup.getCheckedButtonId() == R.id.radio_expense
                ? Transaction.TYPE_EXPENSE
                : Transaction.TYPE_INCOME;
        String category = (String) selectedChip.getTag();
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

    private String formatIsoDate(Calendar calendar) {
        return new SimpleDateFormat(ISO_DATE_PATTERN, Locale.ROOT).format(calendar.getTime());
    }
}
