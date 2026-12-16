package ru.university.lindenread.data.db.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "annotations",
    foreignKeys = @ForeignKey(
        entity = BookFileEntity.class,
        parentColumns = "id",
        childColumns = "file_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index(value = {"file_id"})}
)
public class AnnotationEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "file_id")
    public long fileId;

    @ColumnInfo(name = "selected_text")
    public String selectedText;

    @ColumnInfo(name = "note_comment")
    public String noteComment;

    @ColumnInfo(name = "color_hex", defaultValue = "'#FFEB3B'")
    public String colorHex;

    @ColumnInfo(name = "start_locator")
    public String startLocator;

    @ColumnInfo(name = "end_locator")
    public String endLocator;

    @ColumnInfo(name = "created_at")
    public long createdAt;

    @ColumnInfo(name = "updated_at")
    public long updatedAt;
}
