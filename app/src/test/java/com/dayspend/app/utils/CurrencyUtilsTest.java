package com.dayspend.app.utils;

import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CurrencyUtilsTest {
    @Test
    public void formatsSameStoredAmountWithSelectedCurrencyCode() {
        String ariary = CurrencyUtils.formatAmount(12500L, AppPreferences.CURRENCY_MGA,
                Locale.forLanguageTag("fr"));
        String euros = CurrencyUtils.formatAmount(12500L, AppPreferences.CURRENCY_EUR,
                Locale.forLanguageTag("fr"));

        assertTrue(ariary.endsWith("MGA"));
        assertTrue(euros.endsWith("EUR"));
        assertEquals("12500", ariary.replaceAll("[^0-9]", ""));
        assertEquals("12500", euros.replaceAll("[^0-9]", ""));
    }
}
