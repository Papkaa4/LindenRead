package ru.university.lindenread.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import ru.university.lindenread.data.db.entity.ReadingProgressEntity;
import java.util.List;

@Dao
public interface ProgressDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long saveProgress(ReadingProgressEntity progress);

    @Update
    void updateProgress(ReadingProgressEntity progress);

    @Query("SELECT * FROM reading_progress WHERE file_id = :fileId LIMIT 1")
    LiveData<ReadingProgressEntity> getProgressByFileId(long fileId);

    @Query("SELECT * FROM reading_progress WHERE file_id = :fileId LIMIT 1")
    ReadingProgressEntity getProgressByFileIdSync(long fileId);

    @Query("SELECT * FROM reading_progress WHERE file_id IN (:fileIds)")
    List<ReadingProgressEntity> getProgressForFileIdsSync(List<Long> fileIds);
}
