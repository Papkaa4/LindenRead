package ru.university.lindenread.presentation.library;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import java.util.List;
import ru.university.lindenread.data.repository.BookRepositoryImpl;
import ru.university.lindenread.data.repository.CollectionRepositoryImpl;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.Collection;
import ru.university.lindenread.domain.model.ReadingStatus;
import ru.university.lindenread.domain.repository.BookRepository;
import ru.university.lindenread.domain.repository.CollectionRepository;

public class BookActionsViewModel extends AndroidViewModel {
    private final BookRepository books;
    private final CollectionRepository collections;
    private final LiveData<List<Collection>> allCollections;
    public BookActionsViewModel(@NonNull Application app) {
        super(app);
        books = new BookRepositoryImpl(app);
        collections = new CollectionRepositoryImpl(app);
        allCollections = collections.getAllCollections();
    }
    public LiveData<List<Collection>> getCollections() { return allCollections; }
    public LiveData<List<Book>> getFavoriteBooks() { return books.getFavoriteBooks(); }
    public LiveData<List<Book>> getCompletedBooks() { return books.getBooksByStatus(ReadingStatus.COMPLETED); }
    public LiveData<List<Book>> getBooksInCollection(long collectionId) { return books.getBooksInCollection(collectionId); }
    public LiveData<Collection> getCollection(long collectionId) { return collections.getCollection(collectionId); }
    public void toggleFavorite(long id, BookRepository.ActionCallback callback) { books.toggleFavorite(id, callback); }
    public void setStatus(long id, ReadingStatus status, BookRepository.ActionCallback callback) { books.updateBookStatus(id, status, callback); }
    public void moveToTrash(long id, BookRepository.ActionCallback callback) { books.moveToTrash(id, callback); }
    public void moveToTrash(long id) { books.moveToTrash(id); }
    public void restore(long id) { books.restoreFromTrash(id); }
    public void restore(long id, BookRepository.ActionCallback callback) { books.restoreFromTrash(id, callback); }
    public void permanentlyDelete(long id, BookRepository.ActionCallback callback) { books.deleteBookPermanently(id, callback); }
    public void addToCollection(long bookId, long collectionId, BookRepository.ActionCallback callback) { books.addBookToCollection(bookId, collectionId, callback); }
    public void removeFromCollection(long bookId, long collectionId, BookRepository.ActionCallback callback) { books.removeBookFromCollection(bookId, collectionId, callback); }
    public void createCollectionAndAdd(long bookId, String name, String description, BookRepository.ActionCallback callback) {
        collections.createCollection(name, description, "ic_collection_default", "#62417D", collectionId -> {
            if (collectionId == null) { callback.onResult(false); return; }
            books.addBookToCollection(bookId, collectionId, callback);
        });
    }
}
