package ru.university.lindenread.data.storage;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import ru.university.lindenread.common.Constants;
import ru.university.lindenread.presentation.detail.BookDetailActivity;

public class FileOpenManager {

    private static final String TAG = "LindenRead_FileOpen";

    public static boolean handleIncomingIntent(Context context, Intent intent) {
        if (context == null || intent == null) return false;

        String action = intent.getAction();
        Uri uri = null;

        if (Intent.ACTION_VIEW.equals(action)) {
            uri = intent.getData();
        } else if (Intent.ACTION_SEND.equals(action)) {
            uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        }

        if (uri != null) {
            Log.d(TAG, "Handling incoming external intent URI: " + uri);
            StorageAccessManager.takePersistableUriPermission(context, uri, intent);

            final Uri finalUri = uri;
            ImportManager.importUri(context, uri, false, new ImportManager.ImportCallback() {
                @Override
                public void onSuccess(long bookId, String title) {
                    Log.d(TAG, "External file imported successfully. Opening book ID: " + bookId);
                    openBookDetail(context, bookId);
                }

                @Override
                public void onDuplicateFound(long existingBookId, String title) {
                    Log.d(TAG, "External file already exists in DB. Opening existing book ID: " + existingBookId);
                    openBookDetail(context, existingBookId);
                }

                @Override
                public void onError(Throwable throwable) {
                    Log.e(TAG, "Failed to import external file URI: " + finalUri, throwable);
                }
            });
            return true;
        }
        return false;
    }

    private static void openBookDetail(Context context, long bookId) {
        try {
            Intent detailIntent = new Intent(context, BookDetailActivity.class);
            detailIntent.putExtra(Constants.EXTRA_BOOK_ID, bookId);
            detailIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(detailIntent);
        } catch (Exception e) {
            Log.e(TAG, "Error launching BookDetailActivity", e);
        }
    }
}
