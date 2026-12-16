package ru.university.lindenread.common;

import java.util.Locale;

/** Formats stored byte sizes without inventing a value when the provider reports an unknown size. */
public final class FileSizeFormatter {
    private FileSizeFormatter() { }

    public static String format(long bytes) {
        if (bytes <= 0) return "Размер неизвестен";
        if (bytes < 1024L) return bytes + " Б";
        double kib = bytes / 1024.0;
        if (kib < 1024.0) return String.format(Locale.getDefault(), "%.1f КБ", kib);
        double mib = kib / 1024.0;
        if (mib < 1024.0) return String.format(Locale.getDefault(), "%.1f МБ", mib);
        return String.format(Locale.getDefault(), "%.1f ГБ", mib / 1024.0);
    }
}
