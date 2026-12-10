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
import com.dayspend.app.model.Transaction;
import com.dayspend.app.utils.AppPreferences;
import com.dayspend.app.utils.CategoryUtils;
import com.dayspend.app.utils.CurrencyUtils;

import java.text.DateFormat;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends BaseAdapter {
    public interface OnEditClickListener {
        void onEditClick(Transaction transaction);
    }

    public interface OnDeleteClickListener {
        void onDeleteClick(Transaction transaction);
    }

    private final LayoutInflater inflater;
    private final Context context;
    private final List<Transaction> transactions = new ArrayList<>();
    private OnEditClickListener editClickListener;
    private OnDeleteClickListener deleteClickListener;

    public TransactionAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void setTransactions(List<Transaction> updatedTransactions) {
        transactions.clear();
        transactions.addAll(updatedTransactions);
        notifyDataSetChanged();
    }

    public void setOnEditClickListener(OnEditClickListener listener) {
        editClickListener = listener;
        notifyDataSetChanged();
    }

    public void setOnDeleteClickListener(OnDeleteClickListener listener) {
        deleteClickListener = listener;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return transactions.size();
    }

    @Override
    public Transaction getItem(int position) {
        return transactions.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_transaction, parent, false);
            holder = new ViewHolder(
                    convertView.findViewById(R.id.transaction_category_icon),
                    convertView.findViewById(R.id.transaction_category),
                    convertView.findViewById(R.id.transaction_details),
                    convertView.findViewById(R.id.transaction_amount),
                    convertView.findViewById(R.id.transaction_edit_button),
                    convertView.findViewById(R.id.transaction_delete_button)
            );
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Transaction transaction = getItem(position);
        holder.categoryIcon.setImageResource(CategoryUtils.getCategoryIcon(transaction.getCategory()));
        holder.categoryIcon.setImageTintList(ContextCompat.getColorStateList(
                context, R.color.primary_blue_dark));
        holder.category.setText(CategoryUtils.getCategoryName(context, transaction.getCategory()));
        String description = transaction.getDescription();
        if (description == null || description.trim().isEmpty()) {
            description = context.getString(R.string.no_description);
        }
        holder.details.setText(context.getString(
                R.string.transaction_detail_format, description, formatDate(context, transaction.getDate())));

        boolean isIncome = Transaction.TYPE_INCOME.equals(transaction.getType());
        int amountFormat = isIncome ? R.string.income_amount_format : R.string.expense_amount_format;
        int amountColor = isIncome ? R.color.income_green : R.color.expense_red;
        holder.amount.setText(context.getString(
                amountFormat, CurrencyUtils.formatAmount(context, transaction.getAmount())));
        holder.amount.setTextColor(ContextCompat.getColor(context, amountColor));

        holder.editButton.setVisibility(editClickListener == null ? View.GONE : View.VISIBLE);
        if (editClickListener != null) {
            holder.editButton.setContentDescription(context.getString(R.string.edit_transaction));
            holder.editButton.setOnClickListener(view -> editClickListener.onEditClick(transaction));
        } else {
            holder.editButton.setOnClickListener(null);
        }

        holder.deleteButton.setVisibility(deleteClickListener == null ? View.GONE : View.VISIBLE);
        if (deleteClickListener != null) {
            holder.deleteButton.setContentDescription(context.getString(R.string.delete_transaction));
            holder.deleteButton.setOnClickListener(view -> deleteClickListener.onDeleteClick(transaction));
        } else {
            holder.deleteButton.setOnClickListener(null);
        }
        return convertView;
    }

    private static String formatDate(Context context, String isoDate) {
        SimpleDateFormat isoFormatter = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        ParsePosition position = new ParsePosition(0);
        Date date = isoFormatter.parse(isoDate, position);
        if (date == null || position.getIndex() != isoDate.length()) {
            return isoDate;
        }
        return DateFormat.getDateInstance(DateFormat.MEDIUM, AppPreferences.getLocale(context))
                .format(date);
    }

    private static final class ViewHolder {
        private final ImageView categoryIcon;
        private final TextView category;
        private final TextView details;
        private final TextView amount;
        private final ImageButton editButton;
        private final ImageButton deleteButton;

        private ViewHolder(ImageView categoryIcon, TextView category, TextView details, TextView amount,
                           ImageButton editButton, ImageButton deleteButton) {
            this.categoryIcon = categoryIcon;
            this.category = category;
            this.details = details;
            this.amount = amount;
            this.editButton = editButton;
            this.deleteButton = deleteButton;
        }
    }
}
