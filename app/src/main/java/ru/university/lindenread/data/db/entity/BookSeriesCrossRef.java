package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
    tableName = "book_series_cross_ref",
    primaryKeys = {"book_id", "series_id"},
    foreignKeys = {
        @ForeignKey(entity = BookEntity.class, parentColumns = "id", childColumns = "book_id", onDelete = ForeignKey.CASCADE),
        @ForeignKey(entity = SeriesEntity.class, parentColumns = "id", childColumns = "series_id", onDelete = ForeignKey.CASCADE)
    },
    indices = {@Index(value = {"book_id"}), @Index(value = {"series_id"})}
)
public class BookSeriesCrossRef {
    @ColumnInfo(name = "book_id")
    public long bookId;

    @ColumnInfo(name = "series_id")
    public long seriesId;

    @ColumnInfo(name = "number_in_series")
    public int numberInSeries;
}
