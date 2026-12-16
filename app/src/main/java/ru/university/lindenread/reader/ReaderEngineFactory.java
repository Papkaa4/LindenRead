package ru.university.lindenread.reader;

import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.TextView;

import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.reader.engine.DocxReaderEngine;
import ru.university.lindenread.reader.engine.EpubReaderEngine;
import ru.university.lindenread.reader.engine.Fb2ReaderEngine;
import ru.university.lindenread.reader.engine.MobiReaderEngine;
import ru.university.lindenread.reader.engine.PdfReaderEngine;
import ru.university.lindenread.reader.engine.ReaderEngine;
import ru.university.lindenread.reader.engine.TxtReaderEngine;

public class ReaderEngineFactory {

    public static ReaderEngine createEngine(BookFileType fileType, WebView webView, ImageView imageView) {
        return createEngine(fileType, webView, imageView, null);
    }

    public static ReaderEngine createEngine(BookFileType fileType, WebView webView, ImageView imageView, TextView pageLabel) {
        if (fileType == null || fileType == BookFileType.UNKNOWN) {
            return new TxtReaderEngine(webView);
        }

        switch (fileType) {
            case EPUB:
                return new EpubReaderEngine(webView);
            case PDF:
                return new PdfReaderEngine(imageView, pageLabel);
            case FB2:
                return new Fb2ReaderEngine(webView);
            case DOCX:
                return new DocxReaderEngine(webView);
            case MOBI:
                return new MobiReaderEngine(webView);
            case TXT:
            default:
                return new TxtReaderEngine(webView);
        }
    }
}
