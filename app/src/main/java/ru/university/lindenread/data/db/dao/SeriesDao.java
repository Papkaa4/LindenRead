package ru.university.lindenread.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ru.university.lindenread.data.db.entity.SeriesEntity;

@Dao
public interface SeriesDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertSeries(SeriesEntity series);

    @Query("SELECT * FROM series WHERE name = :name LIMIT 1")
    SeriesEntity getSeriesByName(String name);

    @Query("SELECT * FROM series ORDER BY name ASC")
    LiveData<List<SeriesEntity>> getAllSeries();
}
