package com.dayspend.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.dayspend.app.utils.AppPreferences;

public class DaySpendApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(AppPreferences.isDarkModeEnabled(this)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
        AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(AppPreferences.getLanguage(this)));
    }
}
