package ru.university.lindenread.domain.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.ReadingStatus;

public interface BookRepository {

    LiveData<List<Book>> getAllActiveBooks();

    LiveData<List<Book>> getBooksByStatus(ReadingStatus status);

    LiveData<List<Book>> getFavoriteBooks();

    LiveData<List<Book>> getDeletedBooks();

    LiveData<Book> getBookById(long bookId);
    LiveData<List<Book>> getBooksInCollection(long collectionId);

    void insertBookWithFile(Book book, String filePathOrUri, String fileType, long fileSize, String fileHash, boolean isCopiedInternal, Runnable onComplete);

    void updateBookStatus(long bookId, ReadingStatus status);

    void toggleFavorite(long bookId);

    void moveToTrash(long bookId);

    void restoreFromTrash(long bookId);

    void deleteBookPermanently(long bookId);

    void emptyTrash();
    interface ActionCallback { void onResult(boolean success); }
    void updateBookStatus(long bookId, ReadingStatus status, ActionCallback callback);
    void toggleFavorite(long bookId, ActionCallback callback);
    void moveToTrash(long bookId, ActionCallback callback);
    void addBookToCollection(long bookId, long collectionId, ActionCallback callback);
    void removeBookFromCollection(long bookId, long collectionId, ActionCallback callback);
    void restoreFromTrash(long bookId, ActionCallback callback);
    void deleteBookPermanently(long bookId, ActionCallback callback);
}
