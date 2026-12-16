package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
    tableName = "book_collection_cross_ref",
    primaryKeys = {"book_id", "collection_id"},
    foreignKeys = {
        @ForeignKey(entity = BookEntity.class, parentColumns = "id", childColumns = "book_id", onDelete = ForeignKey.CASCADE),
        @ForeignKey(entity = CollectionEntity.class, parentColumns = "id", childColumns = "collection_id", onDelete = ForeignKey.CASCADE)
    },
    indices = {@Index(value = {"book_id"}), @Index(value = {"collection_id"})}
)
public class BookCollectionCrossRef {
    @ColumnInfo(name = "book_id")
    public long bookId;

    @ColumnInfo(name = "collection_id")
    public long collectionId;

    @ColumnInfo(name = "added_at")
    public long addedAt;
}
