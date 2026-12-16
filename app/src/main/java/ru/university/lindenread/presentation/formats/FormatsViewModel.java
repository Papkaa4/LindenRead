package ru.university.lindenread.presentation.formats;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.university.lindenread.data.repository.BookRepositoryImpl;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.domain.repository.BookRepository;

public class FormatsViewModel extends AndroidViewModel {

    private final BookRepository bookRepository;
    private final LiveData<List<Book>> activeBooks;

    public FormatsViewModel(@NonNull Application application) {
        super(application);
        this.bookRepository = new BookRepositoryImpl(application);
        this.activeBooks = bookRepository.getAllActiveBooks();
    }

    public LiveData<List<Book>> getActiveBooks() {
        return activeBooks;
    }

    public Map<BookFileType, Integer> calculateFormatCounts(List<Book> books) {
        Map<BookFileType, Integer> map = new HashMap<>();
        for (BookFileType type : BookFileType.values()) {
            map.put(type, 0);
        }
        if (books != null) {
            for (Book b : books) {
                if (b.getFiles() != null) {
                    for (BookFile file : b.getFiles()) {
                        BookFileType type = file.getFileType();
                        if (type != null) {
                            int current = map.containsKey(type) ? map.get(type) : 0;
                            map.put(type, current + 1);
                        }
                    }
                }
            }
        }
        return map;
    }
}
