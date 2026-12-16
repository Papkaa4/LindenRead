package ru.university.lindenread.common;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

public class ThemeManager {

    public static void applyAppTheme(Context context) {
        if (context == null) return;
        int mode = ReaderSettingsStore.getAppTheme(context);
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static void setAppTheme(Context context, int nightMode) {
        if (context == null) return;
        ReaderSettingsStore.setAppTheme(context, nightMode);
    }

    public static int getAppTheme(Context context) {
        if (context == null) return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        return ReaderSettingsStore.getAppTheme(context);
    }
}
