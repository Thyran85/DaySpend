package com.dayspend.app.ui;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.fragment.app.Fragment;

import com.dayspend.app.R;
import com.dayspend.app.database.DatabaseHelper;
import com.dayspend.app.utils.AppPreferences;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsFragment extends Fragment {
    private static final String TAG = "SettingsFragment";
    private static final String[] LANGUAGE_CODES = {
            AppPreferences.LANGUAGE_FRENCH,
            AppPreferences.LANGUAGE_ENGLISH
    };
    private static final String[] CURRENCY_CODES = {
            AppPreferences.CURRENCY_MGA,
            AppPreferences.CURRENCY_EUR,
            AppPreferences.CURRENCY_USD
    };

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private DatabaseHelper databaseHelper;
    private ExecutorService databaseExecutor;
    private Spinner languageSpinner;
    private Spinner currencySpinner;
    private Spinner themeSpinner;
    private MaterialButton resetButton;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        databaseHelper = new DatabaseHelper(requireContext().getApplicationContext());
        databaseExecutor = Executors.newSingleThreadExecutor();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        languageSpinner = view.findViewById(R.id.settings_language_spinner);
        currencySpinner = view.findViewById(R.id.settings_currency_spinner);
        themeSpinner = view.findViewById(R.id.settings_theme_spinner);
        resetButton = view.findViewById(R.id.settings_reset_button);

        setSpinnerAdapter(languageSpinner, R.array.settings_language_options);
        setSpinnerAdapter(currencySpinner, R.array.settings_currency_options);
        setSpinnerAdapter(themeSpinner, R.array.settings_theme_options);

        languageSpinner.setSelection(AppPreferences.LANGUAGE_ENGLISH.equals(
                AppPreferences.getLanguage(requireContext())) ? 1 : 0);
        currencySpinner.setSelection(currencyIndex(AppPreferences.getCurrencyCode(requireContext())));
        themeSpinner.setSelection(AppPreferences.isDarkModeEnabled(requireContext()) ? 1 : 0);

        TextView versionView = view.findViewById(R.id.settings_app_version);
        try {
            PackageInfo packageInfo = requireContext().getPackageManager().getPackageInfo(
                    requireContext().getPackageName(), 0);
            String versionName = packageInfo.versionName;
            if (versionName == null || versionName.isEmpty()) {
                versionView.setText(R.string.settings_version_unknown);
            } else {
                versionView.setText(getString(R.string.settings_version_format, versionName));
            }
        } catch (PackageManager.NameNotFoundException exception) {
            Log.e(TAG, "Unable to read application version", exception);
            versionView.setText(R.string.settings_version_unknown);
        }

        languageSpinner.setOnItemSelectedListener(new OnSelectionListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View itemView, int position, long id) {
                String language = LANGUAGE_CODES[position];
                if (!language.equals(AppPreferences.getLanguage(requireContext()))) {
                    AppPreferences.setLanguage(requireContext(), language);
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language));
                }
            }
        });

        currencySpinner.setOnItemSelectedListener(new OnSelectionListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View itemView, int position, long id) {
                AppPreferences.setCurrencyCode(requireContext(), CURRENCY_CODES[position]);
            }
        });

        themeSpinner.setOnItemSelectedListener(new OnSelectionListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View itemView, int position, long id) {
                boolean darkMode = position == 1;
                if (darkMode != AppPreferences.isDarkModeEnabled(requireContext())) {
                    AppPreferences.setDarkModeEnabled(requireContext(), darkMode);
                    AppCompatDelegate.setDefaultNightMode(darkMode
                            ? AppCompatDelegate.MODE_NIGHT_YES
                            : AppCompatDelegate.MODE_NIGHT_NO);
                }
            }
        });

        resetButton.setOnClickListener(v -> showResetConfirmation());
    }

    @Override
    public void onDestroyView() {
        languageSpinner = null;
        currencySpinner = null;
        themeSpinner = null;
        resetButton = null;
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        if (databaseExecutor != null && !databaseExecutor.isShutdown()) {
            databaseExecutor.execute(databaseHelper::close);
            databaseExecutor.shutdown();
        }
        super.onDestroy();
    }

    private void setSpinnerAdapter(Spinner spinner, int arrayResource) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(), arrayResource, R.layout.spinner_category_item);
        adapter.setDropDownViewResource(R.layout.spinner_category_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private int currencyIndex(String currencyCode) {
        for (int index = 0; index < CURRENCY_CODES.length; index++) {
            if (CURRENCY_CODES[index].equals(currencyCode)) {
                return index;
            }
        }
        return 0;
    }

    private void showResetConfirmation() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_reset_title)
                .setMessage(R.string.settings_reset_confirmation)
                .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                .setPositiveButton(R.string.settings_reset_button,
                        (dialog, which) -> deleteAllTransactions())
                .show();
    }

    private void deleteAllTransactions() {
        if (databaseExecutor == null || databaseExecutor.isShutdown()) {
            return;
        }
        resetButton.setEnabled(false);
        databaseExecutor.execute(() -> {
            try {
                databaseHelper.deleteAllTransactions();
                mainHandler.post(() -> showResetResult(true));
            } catch (SQLiteException exception) {
                Log.e(TAG, "Unable to reset transaction data", exception);
                mainHandler.post(() -> showResetResult(false));
            }
        });
    }

    private void showResetResult(boolean success) {
        if (!isAdded() || resetButton == null) {
            return;
        }
        resetButton.setEnabled(true);
        Toast.makeText(requireContext(), success
                ? R.string.settings_reset_done : R.string.settings_reset_error,
                Toast.LENGTH_LONG).show();
    }

    private abstract static class OnSelectionListener implements AdapterView.OnItemSelectedListener {
        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    }
}
