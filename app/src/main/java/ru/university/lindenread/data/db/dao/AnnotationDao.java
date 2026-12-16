package ru.university.lindenread.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ru.university.lindenread.data.db.entity.AnnotationEntity;

@Dao
public interface AnnotationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertAnnotation(AnnotationEntity annotation);

    @Query("DELETE FROM annotations WHERE id = :annotationId")
    void deleteAnnotation(long annotationId);

    @Query("SELECT * FROM annotations WHERE file_id = :fileId ORDER BY created_at DESC")
    LiveData<List<AnnotationEntity>> getAnnotationsForFile(long fileId);
}
