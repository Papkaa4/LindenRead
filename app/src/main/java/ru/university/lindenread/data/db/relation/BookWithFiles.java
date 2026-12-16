package ru.university.lindenread.data.db.relation;

import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.List;

import ru.university.lindenread.data.db.entity.BookEntity;
import ru.university.lindenread.data.db.entity.BookFileEntity;

public class BookWithFiles {
    @Embedded
    public BookEntity book;

    @Relation(
        parentColumn = "id",
        entityColumn = "book_id"
    )
    public List<BookFileEntity> files;
}
