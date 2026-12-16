package ru.university.lindenread;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.entity.BookCollectionCrossRef;
import ru.university.lindenread.data.db.entity.BookEntity;
import ru.university.lindenread.data.db.entity.BookFileEntity;
import ru.university.lindenread.data.db.entity.CollectionEntity;
import ru.university.lindenread.data.db.entity.ReadingProgressEntity;

@RunWith(AndroidJUnit4.class)
public class BookActionsInstrumentedTest {
    private AppDatabase db;
    private long bookId;
    private long fileId;
    private long collectionId;

    @Before public void createDatabase() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        BookEntity book = new BookEntity(); book.title = "Action fixture"; book.status = "UNREAD"; book.createdAt = 1; book.updatedAt = 1;
        bookId = db.bookDao().insertBook(book);
        BookFileEntity file = new BookFileEntity(); file.bookId = bookId; file.filePathOrUri = "content://fixture/book.fb2"; file.fileType = "FB2"; file.dateAdded = 1;
        fileId = db.bookDao().insertFile(file);
        CollectionEntity collection = new CollectionEntity(); collection.name = "Action collection"; collection.createdAt = 1;
        collectionId = db.collectionDao().insertCollection(collection);
    }

    @After public void closeDatabase() { if (db != null) db.close(); }

    @Test public void favoriteAndStatusAreStoredAndReadBack() {
        BookEntity book = db.bookDao().getBookByIdSync(bookId);
        book.isFavorite = true; book.status = "READING"; db.bookDao().updateBook(book);
        BookEntity result = db.bookDao().getBookByIdSync(bookId);
        assertTrue(result.isFavorite);
        assertEquals("READING", result.status);
    }

    @Test public void collectionMembershipCanBeAddedAndRemovedWithoutDeletingBook() {
        BookCollectionCrossRef ref = new BookCollectionCrossRef(); ref.bookId = bookId; ref.collectionId = collectionId; ref.addedAt = 4;
        db.bookDao().insertBookCollectionCrossRef(ref);
        assertEquals(1, db.bookDao().getBooksForCollectionSync(collectionId).size());
        db.bookDao().removeBookFromCollection(bookId, collectionId);
        assertTrue(db.bookDao().getBooksForCollectionSync(collectionId).isEmpty());
        assertNotNull(db.bookDao().getBookByIdSync(bookId));
    }

    @Test public void trashAndRestoreKeepBookFileAndReadingProgress() {
        ReadingProgressEntity progress = new ReadingProgressEntity(); progress.fileId = fileId;
        progress.lastPositionIndex = 12; progress.lastPositionLocator = "scroll:8800"; progress.percentCompleted = 37;
        progress.totalPagesOrChars = 90; progress.updatedAt = 10; db.progressDao().saveProgress(progress);
        db.bookDao().moveToTrash(bookId, 20);
        assertTrue(db.bookDao().getBookByIdSync(bookId).isDeleted);
        db.bookDao().restoreFromTrash(bookId);
        assertFalse(db.bookDao().getBookByIdSync(bookId).isDeleted);
        assertNotNull(db.bookDao().getFileByIdSync(fileId));
        assertEquals("scroll:8800", db.progressDao().getProgressByFileIdSync(fileId).lastPositionLocator);
    }

    @Test public void progressIsIsolatedByFileIdAndLocatorIsRestorable() {
        BookFileEntity secondFile = new BookFileEntity(); secondFile.bookId = bookId; secondFile.filePathOrUri = "content://fixture/book.epub"; secondFile.fileType = "EPUB";
        long secondId = db.bookDao().insertFile(secondFile);
        ReadingProgressEntity one = new ReadingProgressEntity(); one.fileId = fileId; one.lastPositionIndex = 6; one.lastPositionLocator = "scroll:4200"; one.percentCompleted = 25;
        ReadingProgressEntity two = new ReadingProgressEntity(); two.fileId = secondId; two.lastPositionIndex = 2; two.lastPositionLocator = "page:2;offset:900"; two.percentCompleted = 60;
        db.progressDao().saveProgress(one); db.progressDao().saveProgress(two);
        assertEquals("scroll:4200", db.progressDao().getProgressByFileIdSync(fileId).lastPositionLocator);
        assertEquals("page:2;offset:900", db.progressDao().getProgressByFileIdSync(secondId).lastPositionLocator);
    }
}
