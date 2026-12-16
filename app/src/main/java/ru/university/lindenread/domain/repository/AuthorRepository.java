package ru.university.lindenread.domain.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import ru.university.lindenread.domain.model.Author;

public interface AuthorRepository {
    LiveData<List<Author>> getAllAuthors();
    void addAuthor(Author author);
}
