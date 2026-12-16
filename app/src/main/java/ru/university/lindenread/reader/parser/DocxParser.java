package ru.university.lindenread.reader.parser;

import android.content.Context;
import android.net.Uri;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import ru.university.lindenread.data.storage.CoverCacheManager;
import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.TocItem;

public class DocxParser {

    public static class DocxData {
        public Book book = new Book();
        public List<String> paragraphsHtml = new ArrayList<>();
        public List<TocItem> tocItems = new ArrayList<>();
    }

    public static DocxData parseDocx(Context context, Uri uri) throws Exception {
        DocxData data = new DocxData();

        try (InputStream is = context.getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(is)) {

            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("docProps/core.xml".equalsIgnoreCase(entry.getName())) {
                    parseCoreProperties(zis, data.book);
                } else if ("docProps/thumbnail.jpeg".equalsIgnoreCase(entry.getName()) || "docProps/thumbnail.jpg".equalsIgnoreCase(entry.getName())
                        || "docProps/thumbnail.png".equalsIgnoreCase(entry.getName())) {
                    ByteArrayOutputStream thumbnail = new ByteArrayOutputStream();
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = zis.read(buffer)) != -1) {
                        if (thumbnail.size() + (long) read > 16L * 1024L * 1024L) { thumbnail.reset(); break; }
                        thumbnail.write(buffer, 0, read);
                    }
                    String cover = CoverCacheManager.saveCoverBytes(context, thumbnail.toByteArray(), Integer.toHexString(uri.toString().hashCode()));
                    if (cover != null) data.book.setCoverPathOrUri(cover);
                } else if ("word/document.xml".equalsIgnoreCase(entry.getName())) {
                    XmlPullParser parser = Xml.newPullParser();
                    parser.setInput(new InputStreamReader(zis, StandardCharsets.UTF_8));

                    int eventType = parser.getEventType();
                    StringBuilder currentParagraph = new StringBuilder();
                    boolean inParagraph = false;
                    boolean isBold = false;
                    boolean isItalic = false;
                    boolean inText = false;

                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        if (eventType == XmlPullParser.START_TAG) {
                            String tag = parser.getName();
                            if ("p".equalsIgnoreCase(tag) || "w:p".equalsIgnoreCase(tag)) {
                                inParagraph = true;
                                currentParagraph = new StringBuilder();
                            } else if ("t".equalsIgnoreCase(tag) || "w:t".equalsIgnoreCase(tag)) {
                                inText = true;
                            } else if ("b".equalsIgnoreCase(tag) || "w:b".equalsIgnoreCase(tag)) {
                                isBold = true;
                            } else if ("i".equalsIgnoreCase(tag) || "w:i".equalsIgnoreCase(tag)) {
                                isItalic = true;
                            }
                        } else if (eventType == XmlPullParser.END_TAG) {
                            String tag = parser.getName();
                            if ("t".equalsIgnoreCase(tag) || "w:t".equalsIgnoreCase(tag)) inText = false;
                            if ("b".equalsIgnoreCase(tag) || "w:b".equalsIgnoreCase(tag)) isBold = false;
                            if ("i".equalsIgnoreCase(tag) || "w:i".equalsIgnoreCase(tag)) isItalic = false;
                            if ("p".equalsIgnoreCase(tag) || "w:p".equalsIgnoreCase(tag)) {
                                inParagraph = false;
                                if (currentParagraph.length() > 0) {
                                    data.paragraphsHtml.add("<p>" + currentParagraph.toString() + "</p>");
                                }
                            }
                        } else if (eventType == XmlPullParser.TEXT && inParagraph && inText) {
                            String text = parser.getText();
                            if (text != null) {
                                if (isBold) currentParagraph.append("<b>");
                                if (isItalic) currentParagraph.append("<i>");
                                currentParagraph.append(escapeHtml(text));
                                if (isItalic) currentParagraph.append("</i>");
                                if (isBold) currentParagraph.append("</b>");
                            }
                        }
                        eventType = parser.next();
                    }
                }
            }
        }

        if (data.paragraphsHtml.isEmpty()) {
            data.paragraphsHtml.add("<p>Документ DOCX пуст</p>");
        }

        return data;
    }

    private static void parseCoreProperties(InputStream input, Book book) throws Exception {
        XmlPullParser parser = Xml.newPullParser();
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true);
        parser.setInput(input, null);
        String tag = "";
        int event = parser.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) tag = parser.getName();
            else if (event == XmlPullParser.TEXT) {
                String value = parser.getText() == null ? "" : parser.getText().trim();
                if (!value.isEmpty()) {
                    if ("title".equalsIgnoreCase(tag)) book.setTitle(value);
                    else if ("creator".equalsIgnoreCase(tag)) {
                        Author author = new Author(); author.setName(value);
                        if (book.getAuthors().stream().noneMatch(a -> value.equalsIgnoreCase(a.getName()))) book.getAuthors().add(author);
                    } else if ("description".equalsIgnoreCase(tag)) book.setDescription(value);
                    else if ("subject".equalsIgnoreCase(tag) || "keywords".equalsIgnoreCase(tag)) book.setGenre(value);
                    else if ("language".equalsIgnoreCase(tag)) book.setLanguage(value);
                    else if ("created".equalsIgnoreCase(tag)) {
                        java.util.regex.Matcher year = java.util.regex.Pattern.compile("(1[5-9]\\d{2}|20\\d{2}|21\\d{2})").matcher(value);
                        if (year.find()) book.setPublicationYear(Integer.parseInt(year.group(1)));
                    }
                }
            }
            event = parser.next();
        }
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
