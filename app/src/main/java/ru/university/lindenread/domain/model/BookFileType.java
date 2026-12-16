package ru.university.lindenread.domain.model;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

public enum BookFileType {
    EPUB,
    PDF,
    FB2,
    TXT,
    DOCX,
    MOBI,
    UNKNOWN;

    public static BookFileType fromExtension(String fileName) {
        if (fileName == null) return UNKNOWN;
        String lower = fileName.toLowerCase().trim();
        if (lower.endsWith(".epub")) return EPUB;
        if (lower.endsWith(".pdf")) return PDF;
        if (lower.endsWith(".fb2") || lower.endsWith(".fb2.zip")) return FB2;
        if (lower.endsWith(".docx")) return DOCX;
        if (lower.endsWith(".mobi") || lower.endsWith(".prc")) return MOBI;
        if (lower.endsWith(".txt")) return TXT;
        return UNKNOWN;
    }

    public static BookFileType resolveFileType(Context context, Uri uri, String defaultName) {
        String displayName = null;
        String mimeType = null;

        if (context != null && uri != null) {
            try {
                mimeType = context.getContentResolver().getType(uri);
            } catch (Exception ignored) {}

            try (Cursor cursor = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        displayName = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception ignored) {}
        }

        if (displayName == null || displayName.isEmpty()) {
            displayName = defaultName;
        }

        BookFileType typeFromExt = fromExtension(displayName);
        if (typeFromExt != UNKNOWN) {
            return typeFromExt;
        }

        if (mimeType != null) {
            mimeType = mimeType.toLowerCase();
            if (mimeType.contains("pdf")) return PDF;
            if (mimeType.contains("epub")) return EPUB;
            if (mimeType.contains("fictionbook")) return FB2;
            if (mimeType.contains("wordprocessingml") || mimeType.contains("docx")) return DOCX;
            if (mimeType.contains("mobipocket")) return MOBI;
            if (mimeType.contains("text/plain")) return TXT;
        }

        return fromExtension(uri != null ? uri.getLastPathSegment() : null);
    }
}
