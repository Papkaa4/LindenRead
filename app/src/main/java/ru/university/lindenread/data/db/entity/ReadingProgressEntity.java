package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "reading_progress",
    foreignKeys = @ForeignKey(
        entity = BookFileEntity.class,
        parentColumns = "id",
        childColumns = "file_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index(value = {"file_id"}, unique = true)}
)
public class ReadingProgressEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "file_id")
    public long fileId;

    @ColumnInfo(name = "last_position_index", defaultValue = "0")
    public int lastPositionIndex;

    @ColumnInfo(name = "last_position_locator")
    public String lastPositionLocator;

    @ColumnInfo(name = "percent_completed", defaultValue = "0.0")
    public float percentCompleted;

    @ColumnInfo(name = "total_pages_or_chars", defaultValue = "0")
    public int totalPagesOrChars;

    @ColumnInfo(name = "current_chapter_title")
    public String currentChapterTitle;

    @ColumnInfo(name = "updated_at")
    public long updatedAt;
}
