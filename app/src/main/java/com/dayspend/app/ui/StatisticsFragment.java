package com.dayspend.app.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.dayspend.app.R;
import com.dayspend.app.database.DatabaseHelper;
import com.dayspend.app.model.Transaction;
import com.dayspend.app.utils.AppPreferences;
import com.dayspend.app.utils.CategoryUtils;
import com.dayspend.app.utils.CurrencyUtils;
import com.dayspend.app.utils.StatisticsCalculator;
import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StatisticsFragment extends Fragment {
    private static final String TAG = "StatisticsFragment";
    private static final int PERIOD_TODAY = 0;
    private static final int PERIOD_WEEK = 1;
    private static final int PERIOD_MONTH = 2;
    private static final int PERIOD_YEAR = 3;
    private static final int PERIOD_CUSTOM = 4;
    private static final int[] CATEGORY_COLORS = {
            R.color.chart_color_1,
            R.color.chart_color_2,
            R.color.chart_color_3,
            R.color.chart_color_4,
            R.color.chart_color_5,
            R.color.chart_color_6,
            R.color.chart_color_7,
            R.color.chart_color_8,
            R.color.chart_color_9
    };

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private DatabaseHelper databaseHelper;
    private ExecutorService databaseExecutor;
    private View rootView;
    private Spinner periodSpinner;
    private View customPeriodContainer;
    private MaterialButton startDateButton;
    private MaterialButton endDateButton;
    private TextView dateRangeLabel;
    private TextView incomeValue;
    private TextView expensesValue;
    private TextView netValue;
    private TextView categoryEmptyMessage;
    private LinearLayout categoryList;
    private CategoryPieChartView pieChart;
    private MonthlyBarChartView monthlyChart;
    private int selectedPeriod = PERIOD_MONTH;
    private String customStartDate;
    private String customEndDate;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        databaseHelper = new DatabaseHelper(requireContext().getApplicationContext());
        databaseExecutor = Executors.newSingleThreadExecutor();
        initializeCustomDates();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_statistics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rootView = view;
        periodSpinner = view.findViewById(R.id.statistics_period_spinner);
        customPeriodContainer = view.findViewById(R.id.statistics_custom_period);
        startDateButton = view.findViewById(R.id.statistics_start_date_button);
        endDateButton = view.findViewById(R.id.statistics_end_date_button);
        dateRangeLabel = view.findViewById(R.id.statistics_date_range);
        incomeValue = view.findViewById(R.id.statistics_income_value);
        expensesValue = view.findViewById(R.id.statistics_expenses_value);
        netValue = view.findViewById(R.id.statistics_net_value);
        categoryList = view.findViewById(R.id.statistics_category_list);
        categoryEmptyMessage = view.findViewById(R.id.statistics_category_empty);
        pieChart = view.findViewById(R.id.statistics_pie_chart);
        monthlyChart = view.findViewById(R.id.statistics_monthly_chart);

        ArrayAdapter<CharSequence> periodAdapter = ArrayAdapter.createFromResource(
                requireContext(), R.array.statistics_period_options, R.layout.spinner_category_item);
        periodAdapter.setDropDownViewResource(R.layout.spinner_category_dropdown_item);
        periodSpinner.setAdapter(periodAdapter);
        periodSpinner.setSelection(selectedPeriod);
        updateCustomPeriodVisibility();
        updateDateButtons();
        periodSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View itemView, int position, long id) {
                if (selectedPeriod != position) {
                    selectedPeriod = position;
                    updateCustomPeriodVisibility();
                    loadStatistics();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        startDateButton.setOnClickListener(v -> showDatePicker(true));
        endDateButton.setOnClickListener(v -> showDatePicker(false));
        view.findViewById(R.id.statistics_budgets_button).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), BudgetsActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStatistics();
    }

    @Override
    public void onDestroyView() {
        rootView = null;
        periodSpinner = null;
        customPeriodContainer = null;
        startDateButton = null;
        endDateButton = null;
        dateRangeLabel = null;
        incomeValue = null;
        expensesValue = null;
        netValue = null;
        categoryList = null;
        categoryEmptyMessage = null;
        pieChart = null;
        monthlyChart = null;
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        if (databaseExecutor != null && !databaseExecutor.isShutdown()) {
            databaseExecutor.execute(databaseHelper::close);
            databaseExecutor.shutdown();
        }
        super.onDestroy();
    }

    private void initializeCustomDates() {
        Calendar today = Calendar.getInstance(Locale.ROOT);
        customEndDate = formatIsoDate(today);
        today.set(Calendar.DAY_OF_MONTH, 1);
        customStartDate = formatIsoDate(today);
    }

    private void updateCustomPeriodVisibility() {
        if (customPeriodContainer != null) {
            customPeriodContainer.setVisibility(
                    selectedPeriod == PERIOD_CUSTOM ? View.VISIBLE : View.GONE);
        }
    }

    private void updateDateButtons() {
        if (startDateButton == null || endDateButton == null) {
            return;
        }
        startDateButton.setText(getString(R.string.statistics_start_date_format,
                formatDisplayDate(customStartDate)));
        endDateButton.setText(getString(R.string.statistics_end_date_format,
                formatDisplayDate(customEndDate)));
    }

    private void showDatePicker(boolean selectStartDate) {
        String currentIsoDate = selectStartDate ? customStartDate : customEndDate;
        Calendar currentDate = parseIsoDate(currentIsoDate);
        DatePickerDialog picker = new DatePickerDialog(requireContext(), (datePicker, year, month, day) -> {
            Calendar selectedDate = Calendar.getInstance(Locale.ROOT);
            selectedDate.set(year, month, day, 0, 0, 0);
            selectedDate.set(Calendar.MILLISECOND, 0);
            String selectedIsoDate = formatIsoDate(selectedDate);
            if (selectStartDate) {
                customStartDate = selectedIsoDate;
                if (customStartDate.compareTo(customEndDate) > 0) {
                    customEndDate = customStartDate;
                }
            } else {
                customEndDate = selectedIsoDate;
                if (customEndDate.compareTo(customStartDate) < 0) {
                    customStartDate = customEndDate;
                }
            }
            updateDateButtons();
            if (selectedPeriod == PERIOD_CUSTOM) {
                loadStatistics();
            }
        }, currentDate.get(Calendar.YEAR), currentDate.get(Calendar.MONTH),
                currentDate.get(Calendar.DAY_OF_MONTH));
        picker.show();
    }

    private DateRange getSelectedDateRange() {
        if (selectedPeriod == PERIOD_CUSTOM) {
            return new DateRange(customStartDate, customEndDate);
        }

        Calendar start = Calendar.getInstance(Locale.ROOT);
        if (selectedPeriod == PERIOD_TODAY) {
            return new DateRange(formatIsoDate(start), formatIsoDate(start));
        }
        if (selectedPeriod == PERIOD_WEEK) {
            int daysSinceMonday = (start.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            start.add(Calendar.DAY_OF_MONTH, -daysSinceMonday);
            Calendar end = (Calendar) start.clone();
            end.add(Calendar.DAY_OF_MONTH, 6);
            return new DateRange(formatIsoDate(start), formatIsoDate(end));
        }
        if (selectedPeriod == PERIOD_MONTH) {
            Calendar end = (Calendar) start.clone();
            start.set(Calendar.DAY_OF_MONTH, 1);
            end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH));
            return new DateRange(formatIsoDate(start), formatIsoDate(end));
        }
        if (selectedPeriod == PERIOD_YEAR) {
            Calendar end = (Calendar) start.clone();
            start.set(Calendar.MONTH, Calendar.JANUARY);
            start.set(Calendar.DAY_OF_MONTH, 1);
            end.set(Calendar.MONTH, Calendar.DECEMBER);
            end.set(Calendar.DAY_OF_MONTH, 31);
            return new DateRange(formatIsoDate(start), formatIsoDate(end));
        }
        throw new IllegalStateException("Unknown statistics period: " + selectedPeriod);
    }

    private void loadStatistics() {
        View requestedRoot = rootView;
        if (requestedRoot == null || databaseExecutor == null || databaseExecutor.isShutdown()) {
            return;
        }

        DateRange range = getSelectedDateRange();
        dateRangeLabel.setText(getString(R.string.statistics_range_format,
                formatDisplayDate(range.startDate), formatDisplayDate(range.endDate)));
        incomeValue.setText(R.string.loading);
        expensesValue.setText(R.string.loading);
        netValue.setText(R.string.loading);
        categoryEmptyMessage.setText(R.string.loading);
        categoryEmptyMessage.setVisibility(View.VISIBLE);
        categoryList.removeViews(1, Math.max(0, categoryList.getChildCount() - 1));
        pieChart.setData(Collections.emptyList(), getString(R.string.loading));
        monthlyChart.setData(Collections.emptyList(), getString(R.string.income),
                getString(R.string.expenses), getString(R.string.loading));

        databaseExecutor.execute(() -> {
            try {
                List<Transaction> transactions = databaseHelper.getAllTransactions();
                StatisticsCalculator.Summary summary = StatisticsCalculator.calculate(
                        transactions, range.startDate, range.endDate);
                mainHandler.post(() -> showStatistics(requestedRoot, range, summary));
            } catch (SQLiteException exception) {
                Log.e(TAG, "Unable to load statistics from SQLite", exception);
                mainHandler.post(() -> showStatisticsError(requestedRoot));
            }
        });
    }

    private void showStatistics(View requestedRoot, DateRange range,
                                StatisticsCalculator.Summary summary) {
        if (!isAdded() || rootView != requestedRoot) {
            return;
        }

        incomeValue.setText(CurrencyUtils.formatAmount(requireContext(), summary.getIncome()));
        expensesValue.setText(CurrencyUtils.formatAmount(requireContext(), summary.getExpenses()));
        netValue.setText(CurrencyUtils.formatAmount(requireContext(), summary.getNetBalance()));
        netValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));

        List<Map.Entry<String, Long>> categories = new ArrayList<>(
                summary.getExpensesByCategory().entrySet());
        for (int index = categories.size() - 1; index >= 0; index--) {
            if (categories.get(index).getValue() <= 0L) {
                categories.remove(index);
            }
        }
        Collections.sort(categories, (first, second) ->
                Long.compare(second.getValue(), first.getValue()));

        List<CategoryPieChartView.Slice> pieSlices = new ArrayList<>();
        categoryList.removeViews(1, Math.max(0, categoryList.getChildCount() - 1));
        long totalExpenses = summary.getExpenses();
        for (Map.Entry<String, Long> entry : categories) {
            String categoryName = CategoryUtils.getCategoryName(requireContext(), entry.getKey());
            int color = getCategoryColor(entry.getKey());
            pieSlices.add(new CategoryPieChartView.Slice(categoryName, entry.getValue(), color));
            addCategoryRow(categoryName, entry.getValue(), totalExpenses, color);
        }
        boolean noExpenses = categories.isEmpty() || totalExpenses <= 0L;
        categoryEmptyMessage.setVisibility(noExpenses ? View.VISIBLE : View.GONE);
        if (noExpenses) {
            categoryEmptyMessage.setText(R.string.no_expenses_for_period);
        }
        pieChart.setData(pieSlices, getString(R.string.no_expenses_for_period));

        monthlyChart.setData(createMonthlyChartData(summary, range), getString(R.string.income),
                getString(R.string.expenses), getString(R.string.no_transactions_for_period));
    }

    private List<MonthlyBarChartView.MonthData> createMonthlyChartData(
            StatisticsCalculator.Summary summary, DateRange range) {
        List<MonthlyBarChartView.MonthData> data = new ArrayList<>();
        if (summary.getTotalsByMonth().isEmpty()) {
            return data;
        }

        SimpleDateFormat monthKeyFormat = new SimpleDateFormat("yyyy-MM", Locale.ROOT);
        SimpleDateFormat monthLabelFormat = new SimpleDateFormat(
                "MMM yy", AppPreferences.getLocale(requireContext()));
        Calendar month = parseIsoDate(range.startDate);
        month.set(Calendar.DAY_OF_MONTH, 1);
        Calendar lastMonth = parseIsoDate(range.endDate);
        lastMonth.set(Calendar.DAY_OF_MONTH, 1);
        while (!month.after(lastMonth)) {
            String monthKey = monthKeyFormat.format(month.getTime());
            StatisticsCalculator.MonthlyTotals totals = summary.getTotalsByMonth().get(monthKey);
            String label = monthLabelFormat.format(month.getTime());
            data.add(new MonthlyBarChartView.MonthData(label,
                    totals == null ? 0L : totals.getIncome(),
                    totals == null ? 0L : totals.getExpenses()));
            month.add(Calendar.MONTH, 1);
        }
        return data;
    }

    private void addCategoryRow(String categoryName, long amount, long totalExpenses, int color) {
        View row = LayoutInflater.from(requireContext()).inflate(
                R.layout.item_statistics_category, categoryList, false);
        View colorDot = row.findViewById(R.id.statistics_category_color);
        GradientDrawable dotDrawable = new GradientDrawable();
        dotDrawable.setShape(GradientDrawable.OVAL);
        dotDrawable.setColor(color);
        colorDot.setBackground(dotDrawable);
        ((TextView) row.findViewById(R.id.statistics_category_name)).setText(categoryName);
        ((TextView) row.findViewById(R.id.statistics_category_amount))
                .setText(CurrencyUtils.formatAmount(requireContext(), amount));
        double percentage = totalExpenses <= 0L ? 0d : amount * 100d / totalExpenses;
        ((TextView) row.findViewById(R.id.statistics_category_percentage))
                .setText(String.format(AppPreferences.getLocale(requireContext()), "%.1f%%", percentage));
        categoryList.addView(row);
    }

    private int getCategoryColor(String categoryId) {
        String[] categoryIds = CategoryUtils.getCategoryIds();
        for (int index = 0; index < categoryIds.length; index++) {
            if (categoryIds[index].equals(categoryId)) {
                return ContextCompat.getColor(requireContext(),
                        CATEGORY_COLORS[index % CATEGORY_COLORS.length]);
            }
        }
        return ContextCompat.getColor(requireContext(), R.color.primary_blue);
    }

    private void showStatisticsError(View requestedRoot) {
        if (!isAdded() || rootView != requestedRoot) {
            return;
        }
        incomeValue.setText(R.string.data_unavailable);
        expensesValue.setText(R.string.data_unavailable);
        netValue.setText(R.string.data_unavailable);
        categoryList.removeViews(1, Math.max(0, categoryList.getChildCount() - 1));
        categoryEmptyMessage.setText(R.string.statistics_load_error);
        categoryEmptyMessage.setVisibility(View.VISIBLE);
        pieChart.setData(Collections.emptyList(), getString(R.string.statistics_load_error));
        monthlyChart.setData(Collections.emptyList(), getString(R.string.income),
                getString(R.string.expenses), getString(R.string.statistics_load_error));
    }

    private String formatDisplayDate(String isoDate) {
        Calendar date = parseIsoDate(isoDate);
        return DateFormat.getDateInstance(DateFormat.MEDIUM, AppPreferences.getLocale(requireContext()))
                .format(date.getTime());
    }

    private Calendar parseIsoDate(String isoDate) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        formatter.setLenient(false);
        ParsePosition position = new ParsePosition(0);
        Date date = formatter.parse(isoDate, position);
        if (date == null || position.getIndex() != isoDate.length()) {
            throw new IllegalArgumentException("Invalid ISO date: " + isoDate);
        }
        Calendar calendar = Calendar.getInstance(Locale.ROOT);
        calendar.setTime(date);
        return calendar;
    }

    private String formatIsoDate(Calendar calendar) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(calendar.getTime());
    }

    private static final class DateRange {
        private final String startDate;
        private final String endDate;

        private DateRange(String startDate, String endDate) {
            this.startDate = startDate;
            this.endDate = endDate;
        }
    }
}
