package ru.university.lindenread.presentation.home;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

import ru.university.lindenread.data.repository.BookRepositoryImpl;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.repository.BookRepository;

public class HomeViewModel extends AndroidViewModel {

    private final BookRepository bookRepository;
    private final LiveData<List<Book>> activeBooks;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        this.bookRepository = new BookRepositoryImpl(application);
        this.activeBooks = bookRepository.getAllActiveBooks();
    }

    public LiveData<List<Book>> getActiveBooks() {
        return activeBooks;
    }
}
