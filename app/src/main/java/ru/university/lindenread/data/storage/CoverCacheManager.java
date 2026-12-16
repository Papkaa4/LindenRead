package ru.university.lindenread.data.storage;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;

public class CoverCacheManager {

    private static final String TAG = "LindenRead_CoverCache";

    public static String saveCoverBitmap(Context context, Bitmap bitmap, String fileHash) {
        if (context == null || bitmap == null || fileHash == null) return null;
        try {
            File coversDir = new File(context.getFilesDir(), "book_assets/covers");
            if (!coversDir.exists() && !coversDir.mkdirs()) return null;
            File coverFile = new File(coversDir, fileHash + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(coverFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
                fos.flush();
            }
            Log.d(TAG, "Saved cover to: " + coverFile.getAbsolutePath());
            return coverFile.getAbsolutePath();
        } catch (Exception e) {
            Log.e(TAG, "Failed to save cover bitmap", e);
            return null;
        }
    }

    public static String saveCoverBytes(Context context, byte[] bytes, String fileHash) {
        if (context == null || bytes == null || bytes.length == 0 || fileHash == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
            int sample = 1;
            while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1600) sample *= 2;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
            if (bitmap != null) {
                try { return saveCoverBitmap(context, bitmap, fileHash); }
                finally { bitmap.recycle(); }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to decode and save cover bytes", e);
        }
        return null;
    }
}
