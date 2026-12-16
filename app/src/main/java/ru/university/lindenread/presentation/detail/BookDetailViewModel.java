package ru.university.lindenread.presentation.detail;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import ru.university.lindenread.data.repository.BookRepositoryImpl;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.repository.BookRepository;

public class BookDetailViewModel extends AndroidViewModel {

    private final BookRepository bookRepository;

    public BookDetailViewModel(@NonNull Application application) {
        super(application);
        this.bookRepository = new BookRepositoryImpl(application);
    }

    public LiveData<Book> getBookById(long bookId) {
        return bookRepository.getBookById(bookId);
    }
}
