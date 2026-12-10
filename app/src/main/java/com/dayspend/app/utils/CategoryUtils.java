package com.dayspend.app.utils;

import android.content.Context;

import androidx.annotation.DrawableRes;

import com.dayspend.app.R;
import com.dayspend.app.model.Transaction;

public final class CategoryUtils {
    private static final String[] CATEGORY_IDS = {
            Transaction.CATEGORY_FOOD,
            Transaction.CATEGORY_TRANSPORT,
            Transaction.CATEGORY_HOUSING,
            Transaction.CATEGORY_HEALTH,
            Transaction.CATEGORY_EDUCATION,
            Transaction.CATEGORY_LEISURE,
            Transaction.CATEGORY_SALARY,
            Transaction.CATEGORY_ACTIVITIES,
            Transaction.CATEGORY_OTHER
    };

    private static final int[] CATEGORY_LABELS = {
            R.string.category_food,
            R.string.category_transport,
            R.string.category_housing,
            R.string.category_health,
            R.string.category_education,
            R.string.category_leisure,
            R.string.category_salary,
            R.string.category_activities,
            R.string.category_other
    };

    private static final int[] CATEGORY_ICONS = {
            R.drawable.ic_category_food,
            R.drawable.ic_category_transport,
            R.drawable.ic_category_housing,
            R.drawable.ic_category_health,
            R.drawable.ic_category_education,
            R.drawable.ic_category_leisure,
            R.drawable.ic_category_salary,
            R.drawable.ic_category_activities,
            R.drawable.ic_category_other
    };

    private CategoryUtils() {
    }

    public static String[] getCategoryIds() {
        return CATEGORY_IDS.clone();
    }

    public static String[] getCategoryNames(Context context) {
        String[] names = new String[CATEGORY_LABELS.length];
        for (int index = 0; index < CATEGORY_LABELS.length; index++) {
            names[index] = context.getString(CATEGORY_LABELS[index]);
        }
        return names;
    }

    public static String getCategoryName(Context context, String categoryId) {
        for (int index = 0; index < CATEGORY_IDS.length; index++) {
            if (CATEGORY_IDS[index].equals(categoryId)) {
                return context.getString(CATEGORY_LABELS[index]);
            }
        }
        return categoryId == null ? "" : categoryId;
    }

    @DrawableRes
    public static int getCategoryIcon(String categoryId) {
        for (int index = 0; index < CATEGORY_IDS.length; index++) {
            if (CATEGORY_IDS[index].equals(categoryId)) {
                return CATEGORY_ICONS[index];
            }
        }
        return R.drawable.ic_category_other;
    }
}
