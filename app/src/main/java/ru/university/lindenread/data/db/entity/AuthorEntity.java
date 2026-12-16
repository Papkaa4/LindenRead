package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "authors",
    indices = {@Index(value = {"name"}, unique = true)}
)
public class AuthorEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "name")
    public String name;

    @ColumnInfo(name = "sort_name")
    public String sortName;

    @ColumnInfo(name = "biography")
    public String biography;
}
