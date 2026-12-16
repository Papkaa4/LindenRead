package ru.university.lindenread.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ru.university.lindenread.data.db.entity.BookmarkEntity;

@Dao
public interface BookmarkDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertBookmark(BookmarkEntity bookmark);

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    void deleteBookmark(long bookmarkId);

    @Query("SELECT * FROM bookmarks WHERE file_id = :fileId ORDER BY page_or_offset ASC")
    LiveData<List<BookmarkEntity>> getBookmarksForFile(long fileId);
}
