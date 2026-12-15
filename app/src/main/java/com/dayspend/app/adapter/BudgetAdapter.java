package com.dayspend.app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.dayspend.app.R;
import com.dayspend.app.model.MonthlyBudget;
import com.dayspend.app.model.BudgetProgress;
import com.dayspend.app.utils.CategoryUtils;
import com.dayspend.app.utils.CurrencyUtils;
import com.dayspend.app.utils.AppPreferences;

import java.util.ArrayList;
import java.util.List;

public class BudgetAdapter extends BaseAdapter {
    public interface OnBudgetActionListener {
        void onEdit(MonthlyBudget budget);
        void onDelete(MonthlyBudget budget);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final List<BudgetProgress> budgets = new ArrayList<>();
    private final OnBudgetActionListener listener;

    public BudgetAdapter(Context context, OnBudgetActionListener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    public void setBudgets(List<BudgetProgress> values) {
        budgets.clear();
        budgets.addAll(values);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return budgets.size();
    }

    @Override
    public BudgetProgress getItem(int position) {
        return budgets.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View row = convertView == null
                ? inflater.inflate(R.layout.item_budget, parent, false)
                : convertView;
        BudgetProgress progress = getItem(position);
        MonthlyBudget budget = progress.getBudget();

        ImageView icon = row.findViewById(R.id.budget_category_icon);
        TextView category = row.findViewById(R.id.budget_category_name);
        TextView amounts = row.findViewById(R.id.budget_amounts);
        TextView percentage = row.findViewById(R.id.budget_percentage);
        TextView remaining = row.findViewById(R.id.budget_remaining);
        ProgressBar progressBar = row.findViewById(R.id.budget_progress_bar);
        ImageButton edit = row.findViewById(R.id.budget_edit_button);
        ImageButton delete = row.findViewById(R.id.budget_delete_button);

        icon.setImageResource(CategoryUtils.getCategoryIcon(budget.getCategory()));
        icon.setImageTintList(ContextCompat.getColorStateList(context, R.color.primary_blue_dark));
        category.setText(CategoryUtils.getCategoryName(context, budget.getCategory()));
        amounts.setText(context.getString(R.string.budget_spent_of_total,
                CurrencyUtils.formatAmount(context, progress.getSpentAmount()),
                CurrencyUtils.formatAmount(context, progress.getBudgetAmount())));

        int progressColor;
        int remainingString;
        long remainingAmount = progress.getRemainingAmount();
        if (progress.getState() == BudgetProgress.State.EXCEEDED) {
            progressColor = R.color.expense_red;
            remainingString = remainingAmount == 0L
                    ? R.string.budget_fully_used : R.string.budget_over_by;
            remainingAmount = remainingAmount == 0L ? 0L : -remainingAmount;
        } else if (progress.getState() == BudgetProgress.State.APPROACHING_LIMIT) {
            progressColor = R.color.budget_warning;
            remainingString = R.string.budget_remaining;
        } else {
            progressColor = R.color.income_green;
            remainingString = R.string.budget_remaining;
        }
        percentage.setText(context.getString(R.string.budget_usage_percentage,
                String.format(AppPreferences.getLocale(context), "%.1f",
                        progress.getUsagePercentage())));
        remaining.setText(remainingString == R.string.budget_fully_used
                ? context.getString(remainingString)
                : context.getString(remainingString,
                        CurrencyUtils.formatAmount(context, remainingAmount)));
        int color = ContextCompat.getColor(context, progressColor);
        percentage.setTextColor(color);
        remaining.setTextColor(color);
        progressBar.setMax(100);
        progressBar.setProgress((int) Math.min(100d, progress.getUsagePercentage()));
        progressBar.setProgressTintList(ContextCompat.getColorStateList(context, progressColor));
        edit.setOnClickListener(view -> listener.onEdit(budget));
        delete.setOnClickListener(view -> listener.onDelete(budget));
        return row;
    }
}
