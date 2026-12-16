package ru.university.lindenread.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import ru.university.lindenread.data.db.entity.CollectionEntity;

@Dao
public interface CollectionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertCollection(CollectionEntity collection);

    @Update
    void updateCollection(CollectionEntity collection);

    @Query("DELETE FROM collections WHERE id = :collectionId")
    void deleteCollection(long collectionId);

    @Query("SELECT * FROM collections ORDER BY name ASC")
    LiveData<List<CollectionEntity>> getAllCollections();

    @Query("SELECT * FROM collections WHERE id = :collectionId LIMIT 1")
    CollectionEntity getCollectionById(long collectionId);

    @Query("SELECT * FROM collections WHERE id = :collectionId LIMIT 1")
    LiveData<CollectionEntity> observeCollectionById(long collectionId);

    @Query("SELECT * FROM collections ORDER BY name ASC")
    List<CollectionEntity> getAllCollectionsSync();
}
