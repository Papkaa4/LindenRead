package ru.university.lindenread;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.reader.ReaderEngineFactory;
import ru.university.lindenread.reader.engine.DocxReaderEngine;
import ru.university.lindenread.reader.engine.EpubReaderEngine;
import ru.university.lindenread.reader.engine.Fb2ReaderEngine;
import ru.university.lindenread.reader.engine.MobiReaderEngine;
import ru.university.lindenread.reader.engine.PdfReaderEngine;
import ru.university.lindenread.reader.engine.ReaderEngine;
import ru.university.lindenread.reader.engine.TxtReaderEngine;

public class ReaderEngineUnitTest {

    @Test
    public void testReaderEngineFactoryInstantiation() {
        ReaderEngine epubEngine = ReaderEngineFactory.createEngine(BookFileType.EPUB, null, null);
        assertTrue(epubEngine instanceof EpubReaderEngine);

        ReaderEngine pdfEngine = ReaderEngineFactory.createEngine(BookFileType.PDF, null, null);
        assertTrue(pdfEngine instanceof PdfReaderEngine);

        ReaderEngine fb2Engine = ReaderEngineFactory.createEngine(BookFileType.FB2, null, null);
        assertTrue(fb2Engine instanceof Fb2ReaderEngine);

        ReaderEngine txtEngine = ReaderEngineFactory.createEngine(BookFileType.TXT, null, null);
        assertTrue(txtEngine instanceof TxtReaderEngine);

        ReaderEngine docxEngine = ReaderEngineFactory.createEngine(BookFileType.DOCX, null, null);
        assertTrue(docxEngine instanceof DocxReaderEngine);

        ReaderEngine mobiEngine = ReaderEngineFactory.createEngine(BookFileType.MOBI, null, null);
        assertTrue(mobiEngine instanceof MobiReaderEngine);
    }

    @Test
    public void testSupportedFormatsResolution() {
        for (BookFileType type : BookFileType.values()) {
            assertNotNull(type);
        }
        assertEquals(7, BookFileType.values().length);
    }
}
