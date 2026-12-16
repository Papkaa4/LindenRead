package ru.university.lindenread.common;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderTheme;
import ru.university.lindenread.reader.model.ReadingMode;
import ru.university.lindenread.reader.model.TextAlignment;

public final class ReaderSettingsStore {
    private static final String KEY_THEME = "app_night_mode";
    private static final String KEY_LIBRARY_GRID = "library_grid";
    private static final String KEY_LIBRARY_SORT = "library_sort";
    private static final String KEY_RESTORE_PROGRESS = "restore_last_position";
    private static final String KEY_AUTO_SAVE = "auto_save_progress";
    private static final String KEY_REOPEN_BEHAVIOR = "reopen_behavior";
    private static final String KEY_SHOW_TOP = "reader_show_top";
    private static final String KEY_SHOW_BOTTOM = "reader_show_bottom";
    private static final String KEY_TURN_METHOD = "reader_turn_method";
    private static final String KEY_CARD_PROGRESS = "show_card_progress";
    private ReaderSettingsStore() { }

    public static ReaderConfig load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        ReaderConfig config = new ReaderConfig();
        config.setTheme(enumValue(ReaderTheme.class, prefs.getString(Constants.PREF_READER_THEME, ReaderTheme.LIGHT.name()), ReaderTheme.LIGHT));
        config.setFontSizeSp(Math.max(12, Math.min(36, prefs.getInt(Constants.PREF_FONT_SIZE, 18))));
        config.setFontFamily(prefs.getString(Constants.PREF_FONT_FAMILY, "sans-serif"));
        config.setLineHeightRatio(Math.max(1.1f, Math.min(2.0f, prefs.getFloat(Constants.PREF_LINE_SPACING, 1.4f))));
        config.setMarginPaddingDp(Math.max(8, Math.min(40, prefs.getInt(Constants.PREF_MARGIN_SIZE, 16))));
        config.setTextAlignment(enumValue(TextAlignment.class, prefs.getString(Constants.PREF_TEXT_ALIGNMENT, TextAlignment.JUSTIFY.name()), TextAlignment.JUSTIFY));
        config.setReadingMode(getDefaultMode(context));
        return config;
    }

    public static void save(Context context, ReaderConfig config) {
        if (config == null) return;
        context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE).edit()
                .putString(Constants.PREF_READER_THEME, config.getTheme().name())
                .putInt(Constants.PREF_FONT_SIZE, config.getFontSizeSp())
                .putString(Constants.PREF_FONT_FAMILY, config.getFontFamily())
                .putFloat(Constants.PREF_LINE_SPACING, config.getLineHeightRatio())
                .putInt(Constants.PREF_MARGIN_SIZE, config.getMarginPaddingDp())
                .putString(Constants.PREF_TEXT_ALIGNMENT, config.getTextAlignment().name())
                .apply();
    }

    public static ReaderConfig loadForFile(Context context, long fileId) {
        SharedPreferences prefs = prefs(context);
        ReaderConfig config = load(context);
        String prefix = filePrefix(fileId);
        if (!prefs.contains(prefix + "theme")) return config;
        config.setTheme(enumValue(ReaderTheme.class, prefs.getString(prefix + "theme", "LIGHT"), ReaderTheme.LIGHT));
        config.setFontSizeSp(prefs.getInt(prefix + "font", config.getFontSizeSp()));
        config.setFontFamily(prefs.getString(prefix + "font_family", config.getFontFamily()));
        config.setLineHeightRatio(prefs.getFloat(prefix + "line", config.getLineHeightRatio()));
        config.setMarginPaddingDp(prefs.getInt(prefix + "margin", config.getMarginPaddingDp()));
        config.setTextAlignment(enumValue(TextAlignment.class, prefs.getString(prefix + "alignment", config.getTextAlignment().name()), config.getTextAlignment()));
        config.setReadingMode(enumValue(ReadingMode.class, prefs.getString(prefix + "mode", config.getReadingMode().name()), config.getReadingMode()));
        return config;
    }

    public static void saveForFile(Context context, long fileId, ReaderConfig config) {
        if (config == null || fileId < 0) return;
        String prefix = filePrefix(fileId);
        prefs(context).edit().putString(prefix + "theme", config.getTheme().name())
                .putInt(prefix + "font", config.getFontSizeSp()).putString(prefix + "font_family", config.getFontFamily())
                .putFloat(prefix + "line", config.getLineHeightRatio()).putInt(prefix + "margin", config.getMarginPaddingDp())
                .putString(prefix + "alignment", config.getTextAlignment().name()).putString(prefix + "mode", config.getReadingMode().name()).apply();
    }

    public static boolean hasFileOverride(Context context, long fileId) {
        return fileId >= 0 && prefs(context).contains(filePrefix(fileId) + "theme");
    }

    public static void saveDefaults(Context context, ReaderConfig config) { save(context, config); setDefaultMode(context, config.getReadingMode()); }
    public static boolean isGridLibrary(Context c) { return prefs(c).getBoolean(KEY_LIBRARY_GRID, true); }
    public static void setGridLibrary(Context c, boolean value) { prefs(c).edit().putBoolean(KEY_LIBRARY_GRID, value).apply(); }
    public static String getLibrarySort(Context c) { return prefs(c).getString(KEY_LIBRARY_SORT, "recent"); }
    public static void setLibrarySort(Context c, String value) { prefs(c).edit().putString(KEY_LIBRARY_SORT, value).apply(); }
    public static boolean showCardProgress(Context c) { return prefs(c).getBoolean(KEY_CARD_PROGRESS, true); }
    public static void setShowCardProgress(Context c, boolean value) { prefs(c).edit().putBoolean(KEY_CARD_PROGRESS, value).apply(); }
    public static boolean autoSaveProgress(Context c) { return prefs(c).getBoolean(KEY_AUTO_SAVE, true); }
    public static void setAutoSaveProgress(Context c, boolean value) { prefs(c).edit().putBoolean(KEY_AUTO_SAVE, value).apply(); }
    public static boolean restoreLastPosition(Context c) { return prefs(c).getBoolean(KEY_RESTORE_PROGRESS, true); }
    public static void setRestoreLastPosition(Context c, boolean value) { prefs(c).edit().putBoolean(KEY_RESTORE_PROGRESS, value).putString(KEY_REOPEN_BEHAVIOR, value ? "continue" : "beginning").apply(); }
    public static boolean showTopPanel(Context c) { return prefs(c).getBoolean(KEY_SHOW_TOP, true); }
    public static boolean showBottomPanel(Context c) { return prefs(c).getBoolean(KEY_SHOW_BOTTOM, true); }
    public static void setDefaultPanels(Context c, boolean top, boolean bottom) { prefs(c).edit().putBoolean(KEY_SHOW_TOP, top).putBoolean(KEY_SHOW_BOTTOM, bottom).apply(); }
    public static String getTurnMethod(Context c) { return prefs(c).getString(KEY_TURN_METHOD, "both"); }
    public static void setTurnMethod(Context c, String method) { prefs(c).edit().putString(KEY_TURN_METHOD, method).apply(); }
    public static int getAppTheme(Context c) { return prefs(c).getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM); }
    public static void setAppTheme(Context c, int mode) { prefs(c).edit().putInt(KEY_THEME, mode).apply(); AppCompatDelegate.setDefaultNightMode(mode); }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE); }
    private static String filePrefix(long id) { return "reader_file_" + id + "_"; }

    public static ReadingMode getDefaultMode(Context context) {
        String value = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE)
                .getString(Constants.PREF_READER_MODE, ReadingMode.SCROLL.name());
        return enumValue(ReadingMode.class, value, ReadingMode.SCROLL);
    }

    public static void setDefaultMode(Context context, ReadingMode mode) {
        context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE).edit()
                .putString(Constants.PREF_READER_MODE, (mode == null ? ReadingMode.SCROLL : mode).name()).apply();
    }

    private static <T extends Enum<T>> T enumValue(Class<T> type, String value, T fallback) {
        try { return Enum.valueOf(type, value); } catch (Exception ignored) { return fallback; }
    }
}
