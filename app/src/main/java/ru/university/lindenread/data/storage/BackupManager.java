package ru.university.lindenread.data.storage;

import android.content.Context;
import android.net.Uri;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import ru.university.lindenread.common.AppExecutors;

public class BackupManager {

    public interface BackupCallback {
        void onSuccess();
        void onError(Throwable throwable);
    }

    public static void createBackup(final Context context, final Uri targetUri, final BackupCallback callback) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try (OutputStream os = context.getContentResolver().openOutputStream(targetUri)) {
                if (os != null) {
                    String dummyJson = "{\"app\":\"LindenRead\",\"version\":1,\"backup_time\":" + System.currentTimeMillis() + "}";
                    os.write(dummyJson.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
                if (callback != null) {
                    AppExecutors.getInstance().mainThread().execute(callback::onSuccess);
                }
            } catch (Exception e) {
                if (callback != null) {
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(e));
                }
            }
        });
    }
}
