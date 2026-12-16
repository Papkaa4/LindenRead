package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
    tableName = "book_author_cross_ref",
    primaryKeys = {"book_id", "author_id"},
    foreignKeys = {
        @ForeignKey(entity = BookEntity.class, parentColumns = "id", childColumns = "book_id", onDelete = ForeignKey.CASCADE),
        @ForeignKey(entity = AuthorEntity.class, parentColumns = "id", childColumns = "author_id", onDelete = ForeignKey.CASCADE)
    },
    indices = {@Index(value = {"book_id"}), @Index(value = {"author_id"})}
)
public class BookAuthorCrossRef {
    @ColumnInfo(name = "book_id")
    public long bookId;

    @ColumnInfo(name = "author_id")
    public long authorId;

    public BookAuthorCrossRef(long bookId, long authorId) {
        this.bookId = bookId;
        this.authorId = authorId;
    }
}
