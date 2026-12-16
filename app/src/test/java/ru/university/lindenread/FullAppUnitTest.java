package ru.university.lindenread;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.model.Collection;
import ru.university.lindenread.domain.model.ReadingStatus;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderTheme;

public class FullAppUnitTest {

    @Test
    public void testAuthorModel() {
        Author author = new Author();
        author.setName(" Лев Толстой ");
        author.setSortName("Толстой, Лев");

        assertNotNull(author);
        assertEquals(" Лев Толстой ", author.getName());
    }

    @Test
    public void testCollectionModel() {
        Collection collection = new Collection();
        collection.setName("Любимое");
        collection.setBookCount(5);

        assertEquals("Любимое", collection.getName());
        assertEquals(5, collection.getBookCount());
    }

    @Test
    public void testReaderConfigDefaults() {
        ReaderConfig config = new ReaderConfig();
        assertEquals(ReaderTheme.LIGHT, config.getTheme());
        assertEquals(18, config.getFontSizeSp());

        config.setTheme(ReaderTheme.DARK);
        config.setFontSizeSp(22);

        assertEquals(ReaderTheme.DARK, config.getTheme());
        assertEquals(22, config.getFontSizeSp());
    }

    @Test
    public void testTocItemModel() {
        TocItem item = new TocItem("Глава 1", "chapter_1.xhtml", 0, 0);
        assertEquals("Глава 1", item.getTitle());
        assertEquals("chapter_1.xhtml", item.getHref());
        assertEquals(0, item.getPageIndex());
    }
}
