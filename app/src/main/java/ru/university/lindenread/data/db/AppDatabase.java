package ru.university.lindenread.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import ru.university.lindenread.common.Constants;
import ru.university.lindenread.data.db.dao.AnnotationDao;
import ru.university.lindenread.data.db.dao.AuthorDao;
import ru.university.lindenread.data.db.dao.BookDao;
import ru.university.lindenread.data.db.dao.BookmarkDao;
import ru.university.lindenread.data.db.dao.CollectionDao;
import ru.university.lindenread.data.db.dao.ProgressDao;
import ru.university.lindenread.data.db.dao.SeriesDao;
import ru.university.lindenread.data.db.entity.AnnotationEntity;
import ru.university.lindenread.data.db.entity.AuthorEntity;
import ru.university.lindenread.data.db.entity.BookAuthorCrossRef;
import ru.university.lindenread.data.db.entity.BookCollectionCrossRef;
import ru.university.lindenread.data.db.entity.BookEntity;
import ru.university.lindenread.data.db.entity.BookFileEntity;
import ru.university.lindenread.data.db.entity.BookSeriesCrossRef;
import ru.university.lindenread.data.db.entity.BookmarkEntity;
import ru.university.lindenread.data.db.entity.CollectionEntity;
import ru.university.lindenread.data.db.entity.ReadingProgressEntity;
import ru.university.lindenread.data.db.entity.SeriesEntity;

@Database(
    entities = {
        BookEntity.class,
        BookFileEntity.class,
        AuthorEntity.class,
        BookAuthorCrossRef.class,
        SeriesEntity.class,
        BookSeriesCrossRef.class,
        CollectionEntity.class,
        BookCollectionCrossRef.class,
        ReadingProgressEntity.class,
        BookmarkEntity.class,
        AnnotationEntity.class
    },
    version = 3,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE books ADD COLUMN genre TEXT");
        }
    };

    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE book_files ADD COLUMN page_count INTEGER NOT NULL DEFAULT 0");
        }
    };

    private static final Object LOCK = new Object();
    private static volatile AppDatabase sInstance;

    public abstract BookDao bookDao();
    public abstract AuthorDao authorDao();
    public abstract SeriesDao seriesDao();
    public abstract CollectionDao collectionDao();
    public abstract ProgressDao progressDao();
    public abstract BookmarkDao bookmarkDao();
    public abstract AnnotationDao annotationDao();

    public static AppDatabase getInstance(Context context) {
        if (sInstance == null) {
            synchronized (LOCK) {
                if (sInstance == null) {
                    sInstance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            Constants.DATABASE_NAME
                    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build();
                }
            }
        }
        return sInstance;
    }
}
