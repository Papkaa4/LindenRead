package ru.university.lindenread.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.List;

import ru.university.lindenread.common.AppExecutors;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.dao.AuthorDao;
import ru.university.lindenread.data.db.entity.AuthorEntity;
import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.repository.AuthorRepository;

public class AuthorRepositoryImpl implements AuthorRepository {

    private final AuthorDao authorDao;
    private final AppExecutors executors;

    public AuthorRepositoryImpl(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.authorDao = db.authorDao();
        this.executors = AppExecutors.getInstance();
    }

    @Override
    public LiveData<List<Author>> getAllAuthors() {
        return androidx.lifecycle.Transformations.map(authorDao.getAllAuthors(), input -> {
            List<Author> result = new ArrayList<>();
            if (input != null) {
                for (AuthorEntity ae : input) {
                    Author a = new Author();
                    a.setId(ae.id);
                    a.setName(ae.name);
                    a.setSortName(ae.sortName);
                    a.setBiography(ae.biography);
                    result.add(a);
                }
            }
            return result;
        });
    }

    @Override
    public void addAuthor(final Author author) {
        executors.diskIO().execute(() -> {
            AuthorEntity entity = new AuthorEntity();
            entity.name = author.getName();
            entity.sortName = author.getSortName();
            entity.biography = author.getBiography();
            authorDao.insertAuthor(entity);
        });
    }
}
