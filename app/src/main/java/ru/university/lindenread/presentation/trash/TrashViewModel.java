package ru.university.lindenread.presentation.trash;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

import ru.university.lindenread.data.repository.BookRepositoryImpl;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.repository.BookRepository;

public class TrashViewModel extends AndroidViewModel {

    private final BookRepository repository;
    private final LiveData<List<Book>> deletedBooks;

    public TrashViewModel(@NonNull Application application) {
        super(application);
        this.repository = new BookRepositoryImpl(application);
        this.deletedBooks = repository.getDeletedBooks();
    }

    public LiveData<List<Book>> getDeletedBooks() {
        return deletedBooks;
    }

    public void restoreBook(long bookId) {
        repository.restoreFromTrash(bookId);
    }
    public void restoreBook(long bookId, BookRepository.ActionCallback callback) { repository.restoreFromTrash(bookId, callback); }

    public void deletePermanently(long bookId) {
        repository.deleteBookPermanently(bookId);
    }
    public void deletePermanently(long bookId, BookRepository.ActionCallback callback) { repository.deleteBookPermanently(bookId, callback); }

    public void emptyTrash() {
        repository.emptyTrash();
    }
}
