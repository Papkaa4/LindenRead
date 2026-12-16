package ru.university.lindenread.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ru.university.lindenread.data.db.entity.AuthorEntity;

@Dao
public interface AuthorDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertAuthor(AuthorEntity author);

    @Query("SELECT * FROM authors WHERE name = :name LIMIT 1")
    AuthorEntity getAuthorByName(String name);

    @Query("SELECT * FROM authors ORDER BY name ASC")
    LiveData<List<AuthorEntity>> getAllAuthors();

    @Query("SELECT * FROM authors WHERE id = :id LIMIT 1")
    AuthorEntity getAuthorById(long id);
}
