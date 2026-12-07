package com.dayspend.app.utils;

import android.content.Context;

import com.dayspend.app.R;

import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

public final class CurrencyUtils {
    private CurrencyUtils() {
    }

    public static String formatAmount(Context context, long amount) {
        return formatAmount(amount, AppPreferences.getCurrencyCode(context),
                AppPreferences.getLocale(context));
    }

    public static String formatAmount(long amount, String currencyCode, Locale locale) {
        if (currencyCode == null || locale == null) {
            throw new IllegalArgumentException("Currency code and locale are required");
        }
        Currency.getInstance(currencyCode);
        NumberFormat numberFormat = NumberFormat.getIntegerInstance(locale);
        return numberFormat.format(amount) + " " + currencyCode;
    }

    public static String getCurrencyDisplayName(Context context) {
        String currencyCode = AppPreferences.getCurrencyCode(context);
        switch (currencyCode) {
            case AppPreferences.CURRENCY_EUR:
                return context.getString(R.string.settings_currency_eur);
            case AppPreferences.CURRENCY_USD:
                return context.getString(R.string.settings_currency_usd);
            case AppPreferences.CURRENCY_MGA:
            default:
                return context.getString(R.string.settings_currency_mga);
        }
    }
}
