package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "bookmarks",
    foreignKeys = @ForeignKey(
        entity = BookFileEntity.class,
        parentColumns = "id",
        childColumns = "file_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index(value = {"file_id"})}
)
public class BookmarkEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "file_id")
    public long fileId;

    @ColumnInfo(name = "title")
    public String title;

    @ColumnInfo(name = "position_locator")
    public String positionLocator;

    @ColumnInfo(name = "page_or_offset")
    public int pageOrOffset;

    @ColumnInfo(name = "created_at")
    public long createdAt;

    @ColumnInfo(name = "preview_text")
    public String previewText;
}
