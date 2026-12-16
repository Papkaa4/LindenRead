package ru.university.lindenread.presentation.authors;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

import ru.university.lindenread.data.repository.AuthorRepositoryImpl;
import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.repository.AuthorRepository;

public class AuthorsViewModel extends AndroidViewModel {

    private final AuthorRepository repository;
    private final LiveData<List<Author>> authors;

    public AuthorsViewModel(@NonNull Application application) {
        super(application);
        this.repository = new AuthorRepositoryImpl(application);
        this.authors = repository.getAllAuthors();
    }

    public LiveData<List<Author>> getAuthors() {
        return authors;
    }
}
