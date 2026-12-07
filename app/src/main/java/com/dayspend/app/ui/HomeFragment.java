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
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.dayspend.app.R;
import com.dayspend.app.adapter.TransactionAdapter;
import com.dayspend.app.database.DatabaseHelper;
import com.dayspend.app.model.Transaction;
import com.dayspend.app.utils.CurrencyUtils;
import com.google.android.material.button.MaterialButton;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {
    private static final String TAG = "HomeFragment";
    private static final int RECENT_TRANSACTION_LIMIT = 5;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private DatabaseHelper databaseHelper;
    private ExecutorService databaseExecutor;
    private View rootView;
    private TextView balanceValue;
    private TextView incomeValue;
    private TextView expenseValue;
    private TextView recentEmptyMessage;
    private ListView recentTransactionsList;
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
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rootView = view;
        balanceValue = view.findViewById(R.id.balance_value);
        incomeValue = view.findViewById(R.id.income_value);
        expenseValue = view.findViewById(R.id.expense_value);
        recentEmptyMessage = view.findViewById(R.id.recent_empty_message);
        recentTransactionsList = view.findViewById(R.id.recent_transactions_list);
        transactionAdapter = new TransactionAdapter(requireContext());
        recentTransactionsList.setAdapter(transactionAdapter);
        recentTransactionsList.setEmptyView(recentEmptyMessage);

        MaterialButton addTransactionButton = view.findViewById(R.id.add_transaction_button);
        addTransactionButton.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddTransactionActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboard();
    }

    @Override
    public void onDestroyView() {
        rootView = null;
        balanceValue = null;
        incomeValue = null;
        expenseValue = null;
        recentEmptyMessage = null;
        recentTransactionsList = null;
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

    private void loadDashboard() {
        View requestedRoot = rootView;
        if (requestedRoot == null || databaseExecutor == null || databaseExecutor.isShutdown()) {
            return;
        }

        balanceValue.setText(R.string.loading);
        incomeValue.setText(R.string.loading);
        expenseValue.setText(R.string.loading);
        recentEmptyMessage.setText(R.string.loading);
        transactionAdapter.setTransactions(Collections.emptyList());

        databaseExecutor.execute(() -> {
            try {
                long balance = databaseHelper.getBalance();
                long income = databaseHelper.getTotalIncome();
                long expenses = databaseHelper.getTotalExpenses();
                List<Transaction> recentTransactions = databaseHelper.getRecentTransactions(
                        RECENT_TRANSACTION_LIMIT);
                mainHandler.post(() -> showDashboardData(
                        requestedRoot, balance, income, expenses, recentTransactions));
            } catch (SQLiteException exception) {
                Log.e(TAG, "Unable to load dashboard data from SQLite", exception);
                mainHandler.post(() -> showDashboardError(requestedRoot));
            }
        });
    }

    private void showDashboardData(View requestedRoot, long balance, long income, long expenses,
                                   List<Transaction> recentTransactions) {
        if (!isAdded() || rootView != requestedRoot) {
            return;
        }

        balanceValue.setText(CurrencyUtils.formatAmount(requireContext(), balance));
        int balanceColor = balance >= 0L ? R.color.positive_balance : R.color.expense_red;
        balanceValue.setTextColor(ContextCompat.getColor(requireContext(), balanceColor));
        incomeValue.setText(CurrencyUtils.formatAmount(requireContext(), income));
        expenseValue.setText(CurrencyUtils.formatAmount(requireContext(), expenses));
        transactionAdapter.setTransactions(recentTransactions);
        recentEmptyMessage.setText(R.string.no_transactions_yet);
    }

    private void showDashboardError(View requestedRoot) {
        if (!isAdded() || rootView != requestedRoot) {
            return;
        }

        balanceValue.setText(R.string.data_unavailable);
        incomeValue.setText(R.string.data_unavailable);
        expenseValue.setText(R.string.data_unavailable);
        transactionAdapter.setTransactions(Collections.emptyList());
        recentEmptyMessage.setText(R.string.home_load_error);
    }
}
