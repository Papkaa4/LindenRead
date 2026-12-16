package ru.university.lindenread;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.domain.model.ReadingStatus;
import ru.university.lindenread.common.FileSizeFormatter;

public class DatabaseUnitTest {

    @Test
    public void testBookFileTypeExtensionMapping() {
        assertEquals(BookFileType.EPUB, BookFileType.fromExtension("my_book.epub"));
        assertEquals(BookFileType.PDF, BookFileType.fromExtension("document.PDF"));
        assertEquals(BookFileType.FB2, BookFileType.fromExtension("story.fb2"));
        assertEquals(BookFileType.FB2, BookFileType.fromExtension("archive.fb2.zip"));
        assertEquals(BookFileType.DOCX, BookFileType.fromExtension("notes.docx"));
        assertEquals(BookFileType.MOBI, BookFileType.fromExtension("kindle.mobi"));
        assertEquals(BookFileType.TXT, BookFileType.fromExtension("readme.txt"));
    }

    @Test
    public void testBookModelInitialization() {
        Book book = new Book();
        book.setTitle("Тестовая книга");
        book.setStatus(ReadingStatus.READING);

        assertNotNull(book);
        assertEquals("Тестовая книга", book.getTitle());
        assertEquals(ReadingStatus.READING, book.getStatus());
    }

    @Test
    public void fileSizeFormatterDoesNotInventUnknownSizes() {
        assertEquals("Размер неизвестен", FileSizeFormatter.format(0));
        assertEquals("Размер неизвестен", FileSizeFormatter.format(-1));
        assertTrue(FileSizeFormatter.format(850L * 1024L).endsWith("КБ"));
        assertTrue(FileSizeFormatter.format(2_400_000L).endsWith("МБ"));
    }
}
