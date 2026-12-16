package ru.university.lindenread.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import java.util.List;

import ru.university.lindenread.data.db.entity.BookAuthorCrossRef;
import ru.university.lindenread.data.db.entity.BookCollectionCrossRef;
import ru.university.lindenread.data.db.entity.BookEntity;
import ru.university.lindenread.data.db.entity.BookFileEntity;
import ru.university.lindenread.data.db.entity.BookSeriesCrossRef;
import ru.university.lindenread.data.db.relation.BookWithDetails;

@Dao
public interface BookDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertBook(BookEntity book);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertFile(BookFileEntity file);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertBookAuthorCrossRef(BookAuthorCrossRef crossRef);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertBookSeriesCrossRef(BookSeriesCrossRef crossRef);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertBookCollectionCrossRef(BookCollectionCrossRef crossRef);

    @Query("DELETE FROM book_collection_cross_ref WHERE book_id = :bookId AND collection_id = :collectionId")
    void removeBookFromCollection(long bookId, long collectionId);

    @Update
    void updateBook(BookEntity book);

    @Update
    void updateFile(BookFileEntity file);

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    BookEntity getBookByIdSync(long bookId);

    @Transaction
    @Query("SELECT * FROM books WHERE is_deleted = 0 AND status != 'COMPLETED' ORDER BY updated_at DESC")
    LiveData<List<BookWithDetails>> getAllActiveBooksWithDetails();

    @Transaction
    @Query("SELECT * FROM books WHERE is_deleted = 0 AND status = :status ORDER BY updated_at DESC")
    LiveData<List<BookWithDetails>> getBooksByStatus(String status);

    @Transaction
    @Query("SELECT * FROM books WHERE is_deleted = 0 AND is_favorite = 1 ORDER BY updated_at DESC")
    LiveData<List<BookWithDetails>> getFavoriteBooks();

    @Transaction
    @Query("SELECT * FROM books WHERE is_deleted = 1 ORDER BY deleted_at DESC")
    LiveData<List<BookWithDetails>> getDeletedBooks();

    @Transaction
    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    LiveData<BookWithDetails> getBookWithDetailsById(long bookId);

    @Transaction
    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    BookWithDetails getBookWithDetailsByIdSync(long bookId);

    @Transaction
    @Query("SELECT books.* FROM books INNER JOIN book_collection_cross_ref ON books.id = book_collection_cross_ref.book_id WHERE book_collection_cross_ref.collection_id = :collectionId AND books.is_deleted = 0 ORDER BY book_collection_cross_ref.added_at DESC")
    LiveData<List<BookWithDetails>> getBooksForCollection(long collectionId);

    @Transaction
    @Query("SELECT books.* FROM books INNER JOIN book_collection_cross_ref ON books.id = book_collection_cross_ref.book_id WHERE book_collection_cross_ref.collection_id = :collectionId AND books.is_deleted = 0 ORDER BY book_collection_cross_ref.added_at DESC")
    List<BookWithDetails> getBooksForCollectionSync(long collectionId);

    @Query("UPDATE books SET is_deleted = 1, deleted_at = :deletedAt WHERE id = :bookId")
    void moveToTrash(long bookId, long deletedAt);

    @Query("UPDATE books SET is_deleted = 0, deleted_at = NULL WHERE id = :bookId")
    void restoreFromTrash(long bookId);

    @Query("DELETE FROM books WHERE id = :bookId")
    void deleteBookPermanently(long bookId);

    @Query("DELETE FROM books WHERE is_deleted = 1")
    void emptyTrash();

    @Query("SELECT * FROM book_files WHERE file_hash = :hash LIMIT 1")
    BookFileEntity getFileByHash(String hash);

    @Query("SELECT * FROM book_files WHERE id = :fileId LIMIT 1")
    BookFileEntity getFileByIdSync(long fileId);

    @Query("UPDATE book_files SET last_opened_at = :openedAt, page_count = CASE WHEN :pageCount > 0 THEN :pageCount ELSE page_count END WHERE id = :fileId")
    void markFileOpened(long fileId, long openedAt, int pageCount);

    @Query("UPDATE books SET updated_at = :openedAt WHERE id = :bookId")
    void markBookOpened(long bookId, long openedAt);

    @Query("SELECT * FROM books WHERE is_deleted = 0 AND lower(trim(title)) = lower(trim(:title)) ORDER BY created_at ASC")
    @Transaction
    List<BookWithDetails> findActiveBooksByTitle(String title);

    @Query("DELETE FROM book_series_cross_ref WHERE book_id = :bookId")
    void clearSeriesForBook(long bookId);
}
