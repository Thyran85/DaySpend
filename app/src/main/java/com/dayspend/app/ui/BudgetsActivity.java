package com.dayspend.app.ui;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.dayspend.app.R;
import com.dayspend.app.adapter.BudgetAdapter;
import com.dayspend.app.database.DatabaseHelper;
import com.dayspend.app.model.MonthlyBudget;
import com.dayspend.app.utils.AppPreferences;
import com.dayspend.app.utils.CategoryUtils;
import com.dayspend.app.utils.CurrencyUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BudgetsActivity extends AppCompatActivity {
    private static final String TAG = "BudgetsActivity";
    private static final String MONTH_PATTERN = "yyyy-MM";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private DatabaseHelper databaseHelper;
    private ExecutorService databaseExecutor;
    private String selectedMonth;
    private TextView monthLabel;
    private TextView emptyMessage;
    private ListView budgetList;
    private BudgetAdapter adapter;
    private MaterialButton addButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_budgets);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.budgets_root),
                (view, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(systemBars.left, systemBars.top,
                            systemBars.right, systemBars.bottom);
                    return insets;
                });

        databaseHelper = new DatabaseHelper(getApplicationContext());
        databaseExecutor = Executors.newSingleThreadExecutor();
        selectedMonth = formatMonth(Calendar.getInstance());

        monthLabel = findViewById(R.id.budgets_month_label);
        emptyMessage = findViewById(R.id.budgets_empty_message);
        budgetList = findViewById(R.id.budgets_list);
        addButton = findViewById(R.id.budgets_add_button);

        MaterialButton backButton = findViewById(R.id.budgets_back_button);
        MaterialButton previousMonthButton = findViewById(R.id.budgets_previous_month);
        MaterialButton nextMonthButton = findViewById(R.id.budgets_next_month);
        backButton.setOnClickListener(view -> finish());
        previousMonthButton.setOnClickListener(view -> changeMonth(-1));
        nextMonthButton.setOnClickListener(view -> changeMonth(1));
        addButton.setOnClickListener(view -> showBudgetForm(null));

        adapter = new BudgetAdapter(this, new BudgetAdapter.OnBudgetActionListener() {
            @Override
            public void onEdit(MonthlyBudget budget) {
                showBudgetForm(budget);
            }

            @Override
            public void onDelete(MonthlyBudget budget) {
                confirmDelete(budget);
            }
        });
        budgetList.setAdapter(adapter);
        budgetList.setEmptyView(emptyMessage);
        budgetList.setOnItemClickListener((parent, view, position, id) ->
                showBudgetForm(adapter.getItem(position)));
        updateMonthLabel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBudgets();
    }

    @Override
    protected void onDestroy() {
        if (databaseExecutor != null && !databaseExecutor.isShutdown()) {
            databaseExecutor.execute(databaseHelper::close);
            databaseExecutor.shutdown();
        }
        super.onDestroy();
    }

    private void changeMonth(int offset) {
        Calendar month = parseMonth(selectedMonth);
        month.add(Calendar.MONTH, offset);
        selectedMonth = formatMonth(month);
        updateMonthLabel();
        loadBudgets();
    }

    private void updateMonthLabel() {
        Calendar month = parseMonth(selectedMonth);
        Locale locale = AppPreferences.getLocale(this);
        monthLabel.setText(new SimpleDateFormat("MMMM yyyy", locale).format(month.getTime()));
    }

    private void loadBudgets() {
        if (databaseExecutor == null || databaseExecutor.isShutdown()) {
            return;
        }
        String monthToLoad = selectedMonth;
        emptyMessage.setText(R.string.loading);
        adapter.setBudgets(new ArrayList<>());
        databaseExecutor.execute(() -> {
            try {
                List<MonthlyBudget> budgets = databaseHelper.getBudgetsForMonth(monthToLoad);
                mainHandler.post(() -> {
                    if (isFinishing() || !monthToLoad.equals(selectedMonth)) {
                        return;
                    }
                    adapter.setBudgets(budgets);
                    emptyMessage.setText(R.string.budgets_empty);
                });
            } catch (SQLiteException exception) {
                Log.e(TAG, "Unable to load monthly budgets", exception);
                mainHandler.post(() -> {
                    if (!isFinishing() && monthToLoad.equals(selectedMonth)) {
                        adapter.setBudgets(new ArrayList<>());
                        emptyMessage.setText(R.string.budgets_load_error);
                    }
                });
            }
        });
    }

    private void showBudgetForm(MonthlyBudget existingBudget) {
        View form = LayoutInflater.from(this).inflate(R.layout.dialog_budget, null, false);
        TextInputLayout amountLayout = form.findViewById(R.id.budget_amount_layout);
        TextInputEditText amountInput = form.findViewById(R.id.budget_amount_input);
        Spinner categorySpinner = form.findViewById(R.id.budget_category_spinner);

        List<CategoryOption> categories = getExpenseCategories();
        ArrayAdapter<CategoryOption> categoryAdapter = new ArrayAdapter<>(
                this, R.layout.spinner_category_item, categories);
        categoryAdapter.setDropDownViewResource(R.layout.spinner_category_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);

        if (existingBudget != null) {
            for (int index = 0; index < categories.size(); index++) {
                if (categories.get(index).id.equals(existingBudget.getCategory())) {
                    categorySpinner.setSelection(index);
                    break;
                }
            }
            categorySpinner.setEnabled(false);
            amountInput.setText(String.valueOf(existingBudget.getAmount()));
        }
        amountLayout.setHint(getString(R.string.amount_in_currency,
                CurrencyUtils.getCurrencyDisplayName(this)));

        int title = existingBudget == null ? R.string.budget_add_title : R.string.budget_edit_title;
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(
                androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            amountLayout.setError(null);
            String amountText = amountInput.getText() == null
                    ? "" : amountInput.getText().toString().trim();
            if (amountText.isEmpty()) {
                amountLayout.setError(getString(R.string.budget_invalid_amount));
                return;
            }
            final long amount;
            try {
                amount = Long.parseLong(amountText);
                if (amount <= 0L) {
                    throw new NumberFormatException("Amount must be positive");
                }
            } catch (NumberFormatException exception) {
                amountLayout.setError(getString(R.string.budget_invalid_amount));
                return;
            }
            CategoryOption category = (CategoryOption) categorySpinner.getSelectedItem();
            if (category == null) {
                amountLayout.setError(getString(R.string.budget_category_required));
                return;
            }
            dialog.dismiss();
            saveBudget(category, amount, existingBudget != null);
        }));
        dialog.show();
    }

    private List<CategoryOption> getExpenseCategories() {
        String[] ids = CategoryUtils.getCategoryIds();
        List<CategoryOption> options = new ArrayList<>();
        for (String id : ids) {
            if (!com.dayspend.app.model.Transaction.CATEGORY_SALARY.equals(id)) {
                options.add(new CategoryOption(id, CategoryUtils.getCategoryName(this, id)));
            }
        }
        return options;
    }

    private void saveBudget(CategoryOption category, long amount, boolean editing) {
        final MonthlyBudget budget = new MonthlyBudget(category.id, selectedMonth, amount);
        String month = selectedMonth;
        databaseExecutor.execute(() -> {
            try {
                MonthlyBudget existing = databaseHelper.getBudget(category.id, month);
                mainHandler.post(() -> {
                    if (isFinishing()) {
                        return;
                    }
                    if (existing != null && !editing) {
                        new MaterialAlertDialogBuilder(this)
                                .setTitle(R.string.budget_exists_title)
                                .setMessage(getString(R.string.budget_exists_message, category.label))
                                .setNegativeButton(R.string.cancel, null)
                                .setPositiveButton(R.string.budget_update_existing,
                                        (dialog, which) -> persistBudget(budget))
                                .show();
                    } else {
                        persistBudget(budget);
                    }
                });
            } catch (SQLiteException exception) {
                Log.e(TAG, "Unable to check existing monthly budget", exception);
                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        Toast.makeText(this, R.string.budget_save_error, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void persistBudget(MonthlyBudget budget) {
        if (databaseExecutor == null || databaseExecutor.isShutdown()) {
            return;
        }
        addButton.setEnabled(false);
        databaseExecutor.execute(() -> {
            try {
                databaseHelper.upsertBudget(budget);
                mainHandler.post(() -> {
                    if (isFinishing()) {
                        return;
                    }
                    addButton.setEnabled(true);
                    Toast.makeText(this, R.string.budget_saved, Toast.LENGTH_SHORT).show();
                    loadBudgets();
                });
            } catch (SQLiteException | IllegalArgumentException exception) {
                Log.e(TAG, "Unable to save monthly budget", exception);
                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        addButton.setEnabled(true);
                        Toast.makeText(this, R.string.budget_save_error, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void confirmDelete(MonthlyBudget budget) {
        String category = CategoryUtils.getCategoryName(this, budget.getCategory());
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.budget_delete_title)
                .setMessage(getString(R.string.budget_delete_message, category))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete,
                        (dialog, which) -> deleteBudget(budget))
                .show();
    }

    private void deleteBudget(MonthlyBudget budget) {
        databaseExecutor.execute(() -> {
            try {
                databaseHelper.deleteBudget(budget.getCategory(), budget.getMonth());
                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        Toast.makeText(this, R.string.budget_deleted, Toast.LENGTH_SHORT).show();
                        loadBudgets();
                    }
                });
            } catch (SQLiteException | IllegalArgumentException exception) {
                Log.e(TAG, "Unable to delete monthly budget", exception);
                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        Toast.makeText(this, R.string.budget_delete_error, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private Calendar parseMonth(String value) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.YEAR, Integer.parseInt(value.substring(0, 4)));
        calendar.set(Calendar.MONTH, Integer.parseInt(value.substring(5, 7)) - 1);
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        return calendar;
    }

    private String formatMonth(Calendar calendar) {
        return new SimpleDateFormat(MONTH_PATTERN, Locale.ROOT).format(calendar.getTime());
    }

    private static final class CategoryOption {
        private final String id;
        private final String label;

        private CategoryOption(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
