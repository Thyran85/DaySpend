package com.dayspend.app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.dayspend.app.R;
import com.dayspend.app.model.MonthlyBudget;
import com.dayspend.app.utils.CategoryUtils;
import com.dayspend.app.utils.CurrencyUtils;

import java.util.ArrayList;
import java.util.List;

public class BudgetAdapter extends BaseAdapter {
    public interface OnBudgetActionListener {
        void onEdit(MonthlyBudget budget);
        void onDelete(MonthlyBudget budget);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final List<MonthlyBudget> budgets = new ArrayList<>();
    private final OnBudgetActionListener listener;

    public BudgetAdapter(Context context, OnBudgetActionListener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    public void setBudgets(List<MonthlyBudget> values) {
        budgets.clear();
        budgets.addAll(values);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return budgets.size();
    }

    @Override
    public MonthlyBudget getItem(int position) {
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
        MonthlyBudget budget = getItem(position);

        ImageView icon = row.findViewById(R.id.budget_category_icon);
        TextView category = row.findViewById(R.id.budget_category_name);
        TextView amount = row.findViewById(R.id.budget_amount_value);
        ImageButton edit = row.findViewById(R.id.budget_edit_button);
        ImageButton delete = row.findViewById(R.id.budget_delete_button);

        icon.setImageResource(CategoryUtils.getCategoryIcon(budget.getCategory()));
        icon.setImageTintList(ContextCompat.getColorStateList(context, R.color.primary_blue_dark));
        category.setText(CategoryUtils.getCategoryName(context, budget.getCategory()));
        amount.setText(CurrencyUtils.formatAmount(context, budget.getAmount()));
        edit.setOnClickListener(view -> listener.onEdit(budget));
        delete.setOnClickListener(view -> listener.onDelete(budget));
        return row;
    }
}
