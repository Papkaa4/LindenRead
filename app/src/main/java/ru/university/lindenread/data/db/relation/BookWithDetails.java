package ru.university.lindenread.data.db.relation;

import androidx.room.Embedded;
import androidx.room.Relation;
import androidx.room.Junction;

import java.util.List;

import ru.university.lindenread.data.db.entity.AuthorEntity;
import ru.university.lindenread.data.db.entity.BookAuthorCrossRef;
import ru.university.lindenread.data.db.entity.BookEntity;
import ru.university.lindenread.data.db.entity.BookFileEntity;
import ru.university.lindenread.data.db.entity.BookSeriesCrossRef;
import ru.university.lindenread.data.db.entity.SeriesEntity;

public class BookWithDetails {
    @Embedded
    public BookEntity book;

    @Relation(
        parentColumn = "id",
        entityColumn = "book_id"
    )
    public List<BookFileEntity> files;

    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = @Junction(
            value = BookAuthorCrossRef.class,
            parentColumn = "book_id",
            entityColumn = "author_id"
        )
    )
    public List<AuthorEntity> authors;

    @Relation(parentColumn = "id", entityColumn = "book_id")
    public List<BookSeriesCrossRef> seriesRefs;

    @Relation(parentColumn = "id", entityColumn = "id", associateBy = @Junction(
            value = BookSeriesCrossRef.class,
            parentColumn = "book_id",
            entityColumn = "series_id"))
    public List<SeriesEntity> series;
}
