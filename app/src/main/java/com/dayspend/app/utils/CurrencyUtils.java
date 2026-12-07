package com.dayspend.app.utils;

import java.text.NumberFormat;
import java.util.Locale;

public final class CurrencyUtils {
    private static final String ARIARY_SUFFIX = " Ar";

    private CurrencyUtils() {
    }

    public static String formatAmount(long amount) {
        NumberFormat numberFormat = NumberFormat.getIntegerInstance(Locale.getDefault());
        return numberFormat.format(amount) + ARIARY_SUFFIX;
    }
}
