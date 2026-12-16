package ru.university.lindenread;

import android.app.Application;

import ru.university.lindenread.common.ThemeManager;
import ru.university.lindenread.data.db.AppDatabase;

public class LindenApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Apply saved app-wide theme early
        ThemeManager.applyAppTheme(this);
        // Initialize Room Database instance
        AppDatabase.getInstance(this);
    }
}
