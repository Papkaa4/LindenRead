package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "books",
    indices = {
        @Index(value = {"title"}),
        @Index(value = {"status", "is_deleted"})
    }
)
public class BookEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "title")
    public String title;

    @ColumnInfo(name = "subtitle")
    public String subtitle;

    @ColumnInfo(name = "description")
    public String description;

    @ColumnInfo(name = "genre")
    public String genre;

    @ColumnInfo(name = "language")
    public String language;

    @ColumnInfo(name = "publisher")
    public String publisher;

    @ColumnInfo(name = "publication_year")
    public int publicationYear;

    @ColumnInfo(name = "created_at")
    public long createdAt;

    @ColumnInfo(name = "updated_at")
    public long updatedAt;

    @ColumnInfo(name = "is_favorite", defaultValue = "0")
    public boolean isFavorite;

    @ColumnInfo(name = "is_deleted", defaultValue = "0")
    public boolean isDeleted;

    @ColumnInfo(name = "deleted_at")
    public Long deletedAt;

    @ColumnInfo(name = "status", defaultValue = "'UNREAD'")
    public String status;

    @ColumnInfo(name = "cover_path_or_uri")
    public String coverPathOrUri;
}
