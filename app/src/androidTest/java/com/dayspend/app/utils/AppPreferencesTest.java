package com.dayspend.app.utils;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class AppPreferencesTest {
    private Context context;
    private String previousLanguage;
    private String previousCurrency;
    private boolean previousDarkMode;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        previousLanguage = AppPreferences.getLanguage(context);
        previousCurrency = AppPreferences.getCurrencyCode(context);
        previousDarkMode = AppPreferences.isDarkModeEnabled(context);
    }

    @After
    public void tearDown() {
        AppPreferences.setLanguage(context, previousLanguage);
        AppPreferences.setCurrencyCode(context, previousCurrency);
        AppPreferences.setDarkModeEnabled(context, previousDarkMode);
    }

    @Test
    public void persistsLanguageCurrencyAndAppearanceChoices() {
        AppPreferences.setLanguage(context, AppPreferences.LANGUAGE_ENGLISH);
        AppPreferences.setCurrencyCode(context, AppPreferences.CURRENCY_EUR);
        AppPreferences.setDarkModeEnabled(context, true);

        assertEquals(AppPreferences.LANGUAGE_ENGLISH, AppPreferences.getLanguage(context));
        assertEquals(AppPreferences.CURRENCY_EUR, AppPreferences.getCurrencyCode(context));
        assertTrue(AppPreferences.isDarkModeEnabled(context));

        AppPreferences.setLanguage(context, AppPreferences.LANGUAGE_FRENCH);
        AppPreferences.setCurrencyCode(context, AppPreferences.CURRENCY_MGA);
        AppPreferences.setDarkModeEnabled(context, false);
        assertEquals(AppPreferences.LANGUAGE_FRENCH, AppPreferences.getLanguage(context));
        assertEquals(AppPreferences.CURRENCY_MGA, AppPreferences.getCurrencyCode(context));
        assertFalse(AppPreferences.isDarkModeEnabled(context));
    }
}
