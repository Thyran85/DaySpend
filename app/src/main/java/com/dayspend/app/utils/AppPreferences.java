package com.dayspend.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

public final class AppPreferences {
    public static final String LANGUAGE_FRENCH = "fr";
    public static final String LANGUAGE_ENGLISH = "en";
    public static final String CURRENCY_MGA = "MGA";
    public static final String CURRENCY_EUR = "EUR";
    public static final String CURRENCY_USD = "USD";

    private static final String PREFERENCES_NAME = "dayspend_preferences";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_CURRENCY = "currency";
    private static final String KEY_DARK_MODE = "dark_mode";

    private AppPreferences() {
    }

    public static String getLanguage(Context context) {
        String language = preferences(context).getString(KEY_LANGUAGE, LANGUAGE_FRENCH);
        return LANGUAGE_ENGLISH.equals(language) ? LANGUAGE_ENGLISH : LANGUAGE_FRENCH;
    }

    public static void setLanguage(Context context, String language) {
        if (!LANGUAGE_FRENCH.equals(language) && !LANGUAGE_ENGLISH.equals(language)) {
            throw new IllegalArgumentException("Unsupported language: " + language);
        }
        preferences(context).edit().putString(KEY_LANGUAGE, language).apply();
    }

    public static Locale getLocale(Context context) {
        return Locale.forLanguageTag(getLanguage(context));
    }

    public static String getCurrencyCode(Context context) {
        String currency = preferences(context).getString(KEY_CURRENCY, CURRENCY_MGA);
        return isSupportedCurrency(currency) ? currency : CURRENCY_MGA;
    }

    public static void setCurrencyCode(Context context, String currency) {
        if (!isSupportedCurrency(currency)) {
            throw new IllegalArgumentException("Unsupported currency: " + currency);
        }
        preferences(context).edit().putString(KEY_CURRENCY, currency).apply();
    }

    public static boolean isDarkModeEnabled(Context context) {
        return preferences(context).getBoolean(KEY_DARK_MODE, false);
    }

    public static void setDarkModeEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    private static boolean isSupportedCurrency(String currency) {
        return CURRENCY_MGA.equals(currency)
                || CURRENCY_EUR.equals(currency)
                || CURRENCY_USD.equals(currency);
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(
                PREFERENCES_NAME, Context.MODE_PRIVATE);
    }
}
