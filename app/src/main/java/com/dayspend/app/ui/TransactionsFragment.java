package com.dayspend.app.ui;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.dayspend.app.R;
import com.dayspend.app.adapter.TransactionAdapter;
import com.dayspend.app.database.DatabaseHelper;
import com.dayspend.app.model.Transaction;
import com.dayspend.app.utils.CategoryUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TransactionsFragment extends Fragment {
    private static final String TAG = "TransactionsFragment";
    private static final int TYPE_ALL = 0;
    private static final int TYPE_INCOME = 1;
    private static final int TYPE_EXPENSE = 2;
    private static final int PERIOD_ALL = 0;
    private static final int PERIOD_TODAY = 1;
    private static final int PERIOD_WEEK = 2;
    private static final int PERIOD_MONTH = 3;
    private static final int SORT_NEWEST = 0;
    private static final int SORT_OLDEST = 1;
    private static final int SORT_AMOUNT_ASCENDING = 2;
    private static final int SORT_AMOUNT_DESCENDING = 3;

    private static final Comparator<Transaction> NEWEST_FIRST = (left, right) -> {
        int dateComparison = right.getDate().compareTo(left.getDate());
        return dateComparison != 0 ? dateComparison : Long.compare(right.getId(), left.getId());
    };
    private static final Comparator<Transaction> OLDEST_FIRST = (left, right) -> {
        int dateComparison = left.getDate().compareTo(right.getDate());
        return dateComparison != 0 ? dateComparison : Long.compare(left.getId(), right.getId());
    };

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<Transaction> allTransactions = new ArrayList<>();
    private DatabaseHelper databaseHelper;
    private ExecutorService databaseExecutor;
    private View rootView;
    private EditText searchInput;
    private Spinner typeFilter;
    private Spinner periodFilter;
    private Spinner sortFilter;
    private ListView transactionsList;
    private TextView emptyMessage;
    private TransactionAdapter transactionAdapter;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        databaseHelper = new DatabaseHelper(requireContext().getApplicationContext());
        databaseExecutor = Executors.newSingleThreadExecutor();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_transactions, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rootView = view;
        searchInput = view.findViewById(R.id.transaction_search_input);
        typeFilter = view.findViewById(R.id.transaction_type_filter);
        periodFilter = view.findViewById(R.id.transaction_period_filter);
        sortFilter = view.findViewById(R.id.transaction_sort_filter);
        transactionsList = view.findViewById(R.id.transactions_list);
        emptyMessage = view.findViewById(R.id.transactions_empty_message);
        transactionAdapter = new TransactionAdapter(requireContext());
        transactionAdapter.setOnEditClickListener(this::openTransactionForEditing);
        transactionAdapter.setOnDeleteClickListener(this::confirmDelete);
        transactionsList.setAdapter(transactionAdapter);
        transactionsList.setEmptyView(emptyMessage);
        transactionsList.setOnItemClickListener((parent, row, position, id) ->
                openTransactionForEditing(transactionAdapter.getItem(position)));

        setSpinnerOptions(typeFilter, new String[]{
                getString(R.string.filter_all), getString(R.string.income), getString(R.string.expenses)
        });
        setSpinnerOptions(periodFilter, new String[]{
                getString(R.string.period_all_dates), getString(R.string.period_today),
                getString(R.string.period_this_week), getString(R.string.period_this_month)
        });
        setSpinnerOptions(sortFilter, new String[]{
                getString(R.string.sort_newest), getString(R.string.sort_oldest),
                getString(R.string.sort_amount_ascending), getString(R.string.sort_amount_descending)
        });

        searchInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(android.text.Editable text) {
            }
        });
        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View itemView, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        typeFilter.setOnItemSelectedListener(filterListener);
        periodFilter.setOnItemSelectedListener(filterListener);
        sortFilter.setOnItemSelectedListener(filterListener);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTransactions();
    }

    @Override
    public void onDestroyView() {
        rootView = null;
        searchInput = null;
        typeFilter = null;
        periodFilter = null;
        sortFilter = null;
        transactionsList = null;
        emptyMessage = null;
        transactionAdapter = null;
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        if (databaseExecutor != null) {
            databaseExecutor.execute(databaseHelper::close);
            databaseExecutor.shutdown();
        }
        super.onDestroy();
    }

    private void setSpinnerOptions(Spinner spinner, String[] options) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(), R.layout.spinner_category_item, options);
        adapter.setDropDownViewResource(R.layout.spinner_category_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void loadTransactions() {
        View requestedRoot = rootView;
        if (requestedRoot == null || databaseExecutor == null || databaseExecutor.isShutdown()) {
            return;
        }

        emptyMessage.setText(R.string.loading);
        transactionAdapter.setTransactions(Collections.emptyList());
        databaseExecutor.execute(() -> {
            try {
                List<Transaction> loadedTransactions = databaseHelper.getAllTransactions();
                mainHandler.post(() -> {
                    if (!isAdded() || rootView != requestedRoot) {
                        return;
                    }
                    allTransactions.clear();
                    allTransactions.addAll(loadedTransactions);
                    applyFilters();
                });
            } catch (SQLiteException exception) {
                Log.e(TAG, "Unable to load transactions from SQLite", exception);
                mainHandler.post(() -> showLoadError(requestedRoot));
            }
        });
    }

    private void showLoadError(View requestedRoot) {
        if (!isAdded() || rootView != requestedRoot) {
            return;
        }
        allTransactions.clear();
        transactionAdapter.setTransactions(Collections.emptyList());
        emptyMessage.setText(R.string.transactions_load_error);
    }

    private void applyFilters() {
        if (rootView == null || transactionAdapter == null) {
            return;
        }

        String query = searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        int selectedType = typeFilter.getSelectedItemPosition();
        int selectedPeriod = periodFilter.getSelectedItemPosition();
        int selectedSort = sortFilter.getSelectedItemPosition();
        String today = formatIsoDate(new Date());
        String weekStart = getWeekStartDate();
        String currentMonth = today.substring(0, 7);
        List<Transaction> filteredTransactions = new ArrayList<>();

        for (Transaction transaction : allTransactions) {
            if (!matchesType(transaction, selectedType)
                    || !matchesPeriod(transaction, selectedPeriod, today, weekStart, currentMonth)
                    || !matchesSearch(transaction, query)) {
                continue;
            }
            filteredTransactions.add(transaction);
        }

        sortTransactions(filteredTransactions, selectedSort);
        transactionAdapter.setTransactions(filteredTransactions);
        emptyMessage.setText(allTransactions.isEmpty()
                ? R.string.no_transactions_yet
                : R.string.no_matching_transactions);
    }

    private boolean matchesType(Transaction transaction, int selectedType) {
        if (selectedType == TYPE_INCOME) {
            return Transaction.TYPE_INCOME.equals(transaction.getType());
        }
        if (selectedType == TYPE_EXPENSE) {
            return Transaction.TYPE_EXPENSE.equals(transaction.getType());
        }
        return selectedType == TYPE_ALL;
    }

    private boolean matchesPeriod(Transaction transaction, int selectedPeriod, String today,
                                  String weekStart, String currentMonth) {
        String date = transaction.getDate();
        if (selectedPeriod == PERIOD_TODAY) {
            return today.equals(date);
        }
        if (selectedPeriod == PERIOD_WEEK) {
            return date.compareTo(weekStart) >= 0 && date.compareTo(today) <= 0;
        }
        if (selectedPeriod == PERIOD_MONTH) {
            return date.startsWith(currentMonth);
        }
        return selectedPeriod == PERIOD_ALL;
    }

    private boolean matchesSearch(Transaction transaction, String query) {
        if (query.isEmpty()) {
            return true;
        }
        String description = transaction.getDescription() == null
                ? ""
                : transaction.getDescription().toLowerCase(Locale.ROOT);
        String categoryId = transaction.getCategory().toLowerCase(Locale.ROOT);
        String categoryName = CategoryUtils.getCategoryName(
                requireContext(), transaction.getCategory()).toLowerCase(Locale.ROOT);
        return description.contains(query) || categoryId.contains(query) || categoryName.contains(query);
    }

    private void sortTransactions(List<Transaction> transactions, int selectedSort) {
        if (selectedSort == SORT_OLDEST) {
            Collections.sort(transactions, OLDEST_FIRST);
        } else if (selectedSort == SORT_AMOUNT_ASCENDING) {
            Collections.sort(transactions, (left, right) -> {
                int amountComparison = Long.compare(left.getAmount(), right.getAmount());
                return amountComparison != 0 ? amountComparison : NEWEST_FIRST.compare(left, right);
            });
        } else if (selectedSort == SORT_AMOUNT_DESCENDING) {
            Collections.sort(transactions, (left, right) -> {
                int amountComparison = Long.compare(right.getAmount(), left.getAmount());
                return amountComparison != 0 ? amountComparison : NEWEST_FIRST.compare(left, right);
            });
        } else if (selectedSort == SORT_NEWEST) {
            Collections.sort(transactions, NEWEST_FIRST);
        }
    }

    private void openTransactionForEditing(Transaction transaction) {
        Intent intent = new Intent(requireContext(), AddTransactionActivity.class);
        intent.putExtra(AddTransactionActivity.EXTRA_TRANSACTION_ID, transaction.getId());
        startActivity(intent);
    }

    private void confirmDelete(Transaction transaction) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_transaction_title)
                .setMessage(R.string.delete_transaction_confirmation)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete,
                        (dialog, which) -> deleteTransaction(transaction.getId()))
                .show();
    }

    private void deleteTransaction(long transactionId) {
        databaseExecutor.execute(() -> {
            try {
                int deletedRows = databaseHelper.deleteTransaction(transactionId);
                mainHandler.post(() -> {
                    if (!isAdded()) {
                        return;
                    }
                    Toast.makeText(requireContext(), deletedRows > 0
                            ? R.string.transaction_deleted
                            : R.string.transaction_not_found, Toast.LENGTH_SHORT).show();
                    loadTransactions();
                });
            } catch (SQLiteException exception) {
                Log.e(TAG, "Unable to delete transaction from SQLite", exception);
                mainHandler.post(() -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), R.string.transaction_delete_failed,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private String getWeekStartDate() {
        Calendar calendar = Calendar.getInstance();
        int daysSinceMonday = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        calendar.add(Calendar.DAY_OF_MONTH, -daysSinceMonday);
        return formatIsoDate(calendar.getTime());
    }

    private String formatIsoDate(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(date);
    }
}
