package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "book_files",
    foreignKeys = @ForeignKey(
        entity = BookEntity.class,
        parentColumns = "id",
        childColumns = "book_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {
        @Index(value = {"book_id"}),
        @Index(value = {"file_hash"})
    }
)
public class BookFileEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "book_id")
    public long bookId;

    @ColumnInfo(name = "file_path_or_uri")
    public String filePathOrUri;

    @ColumnInfo(name = "file_type")
    public String fileType;

    @ColumnInfo(name = "file_size")
    public long fileSize;

    @ColumnInfo(name = "file_hash")
    public String fileHash;

    @ColumnInfo(name = "date_added")
    public long dateAdded;

    @ColumnInfo(name = "is_copied_internal", defaultValue = "0")
    public boolean isCopiedInternal;

    @ColumnInfo(name = "last_opened_at")
    public Long lastOpenedAt;

    @ColumnInfo(name = "page_count", defaultValue = "0")
    public int pageCount;
}
