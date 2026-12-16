package ru.university.lindenread.data.storage;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class LocalFileStore {

    public static File copyFileToInternalStorage(Context context, Uri uri, String fileName) {
        if (context == null || uri == null) return null;
        try {
            File booksDir = new File(context.getFilesDir(), "books");
            if (!booksDir.exists()) {
                booksDir.mkdirs();
            }

            File destFile = new File(booksDir, System.currentTimeMillis() + "_" + fileName);
            try (InputStream is = context.getContentResolver().openInputStream(uri);
                 OutputStream os = new FileOutputStream(destFile)) {
                if (is == null) return null;
                byte[] buffer = new byte[8192];
                int read;
                while ((read = is.read(buffer)) != -1) {
                    os.write(buffer, 0, read);
                }
                os.flush();
            }
            return destFile;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
