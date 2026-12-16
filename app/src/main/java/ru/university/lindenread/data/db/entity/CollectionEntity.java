package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "collections",
    indices = {@Index(value = {"name"}, unique = true)}
)
public class CollectionEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "name")
    public String name;

    @ColumnInfo(name = "description")
    public String description;

    @ColumnInfo(name = "created_at")
    public long createdAt;

    @ColumnInfo(name = "icon_name", defaultValue = "'ic_collection_default'")
    public String iconName;

    @ColumnInfo(name = "color_hex", defaultValue = "'#1B6B93'")
    public String colorHex;
}
