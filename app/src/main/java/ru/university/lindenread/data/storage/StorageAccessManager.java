package ru.university.lindenread.data.storage;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.InputStream;

public class StorageAccessManager {

    public static void takePersistableUriPermission(Context context, Uri uri, Intent intent) {
        if (context == null || uri == null) return;
        try {
            int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
            if (intent != null && (intent.getFlags() & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) != 0) {
                takeFlags |= Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            }
            context.getContentResolver().takePersistableUriPermission(uri, takeFlags);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static boolean isFileAccessible(Context context, String uriString) {
        if (context == null || uriString == null) return false;
        try {
            Uri uri = Uri.parse(uriString);
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                return is != null;
            }
        } catch (Exception e) {
            return false;
        }
    }
}
