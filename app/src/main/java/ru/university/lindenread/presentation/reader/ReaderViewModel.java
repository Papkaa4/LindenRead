package ru.university.lindenread.presentation.reader;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import ru.university.lindenread.data.repository.BookRepositoryImpl;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.repository.BookRepository;

public class ReaderViewModel extends AndroidViewModel {

    private final BookRepository bookRepository;

    public ReaderViewModel(@NonNull Application application) {
        super(application);
        this.bookRepository = new BookRepositoryImpl(application);
    }

    public LiveData<Book> getBookById(long bookId) {
        return bookRepository.getBookById(bookId);
    }
}
