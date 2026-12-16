package ru.university.lindenread.reader.parser;

import android.content.Context;
import android.net.Uri;
import android.util.Base64;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.TocItem;

/** Streaming FictionBook 2 parser. The XML tree is never materialized in memory. */
public final class Fb2Parser {
    private static final String XLINK_NS = "http://www.w3.org/1999/xlink";
    private static final long MAX_BINARY_BYTES = 64L * 1024L * 1024L;

    public static final class Fb2Data {
        public final Book book = new Book();
        public final List<String> sectionsHtml = new ArrayList<>();
        public final List<TocItem> tocItems = new ArrayList<>();
        public final List<String> genres = new ArrayList<>();
        public String seriesName;
        public int seriesNumber;
        /** Binary id to cache file, used by the reader's local resource handler. */
        public final Map<String, File> images = new LinkedHashMap<>();
        public String coverImageId;
        public final Map<String, String> imageMimeTypes = new HashMap<>();
    }

    private Fb2Parser() { }

    public static Fb2Data parseFb2(Context context, Uri uri) throws Exception {
        if (context == null || uri == null) throw new IllegalArgumentException("FB2 URI is required");
        Fb2Data data = new Fb2Data();
        File imageDir = new File(context.getFilesDir(), "book_assets/fb2/" + Integer.toHexString(uri.toString().hashCode()));
        if (!imageDir.exists() && !imageDir.mkdirs()) throw new IllegalStateException("Не удалось подготовить кэш изображений FB2");

        try (InputStream source = context.getContentResolver().openInputStream(uri)) {
            if (source == null) throw new IllegalStateException("Не удалось открыть FB2-файл");
            BufferedInputStream buffered = new BufferedInputStream(source);
            buffered.mark(4);
            int a = buffered.read();
            int b = buffered.read();
            buffered.reset();
            InputStream xmlStream = (a == 'P' && b == 'K') ? findFb2Entry(buffered) : buffered;
            if (xmlStream == null) throw new IllegalArgumentException("В ZIP-архиве не найден FB2-документ");
            parseXml(context, uri, xmlStream, imageDir, data);
        }

        if (data.sectionsHtml.isEmpty()) throw new IllegalArgumentException("В FB2 отсутствует читаемое содержимое");
        if (data.book.getTitle() == null || data.book.getTitle().trim().isEmpty()) data.book.setTitle("Без названия");
        if (!data.book.getAuthors().isEmpty()) {
            List<String> names = new ArrayList<>();
            for (Author author : data.book.getAuthors()) names.add(author.getName());
            data.book.setSubtitle(join(names, ", "));
        }
        return data;
    }

    private static InputStream findFb2Entry(BufferedInputStream source) throws Exception {
        ZipInputStream zip = new ZipInputStream(source);
        ZipEntry entry;
        while ((entry = zip.getNextEntry()) != null) {
            if (!entry.isDirectory() && entry.getName().toLowerCase(Locale.ROOT).endsWith(".fb2")) return zip;
        }
        return null;
    }

    private static void parseXml(Context context, Uri uri, InputStream input, File imageDir, Fb2Data data) throws Exception {
        XmlPullParser parser = Xml.newPullParser();
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true);
        parser.setInput(input, null); // Honor BOM/XML declaration (UTF-8/UTF-16 and declared encodings).

        StringBuilder html = null;
        String activeBinaryId = null;
        BinaryWriter binary = null;
        String coverHref = null;
        int sectionDepth = 0;
        int topSectionIndex = -1;
        int bodyDepth = 0;
        int titleInfoDepth = 0;
        int authorDepth = 0;
        Author currentAuthor = null;
        int sequenceDepth = 0;
        int coverPageDepth = 0;
        int topSectionDepth = 0;
        boolean readingSectionTitle = false;
        StringBuilder sectionTitle = new StringBuilder();
        String captureTag = null;
        int captureDepth = -1;
        StringBuilder captured = new StringBuilder();
        Map<String, String> metadataText = new HashMap<>();
        boolean inBinary = false;

        int event = parser.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                String tag = parser.getName().toLowerCase(Locale.ROOT);
                int depth = parser.getDepth();

                if ("body".equals(tag)) bodyDepth = depth;
                if ("title-info".equals(tag)) titleInfoDepth = depth;
                if ("author".equals(tag) && titleInfoDepth > 0) {
                    authorDepth = depth;
                    currentAuthor = new Author();
                }
                if ("sequence".equals(tag) && titleInfoDepth > 0) {
                    sequenceDepth = depth;
                    data.seriesName = attribute(parser, "name");
                    String number = attribute(parser, "number");
                    try { data.seriesNumber = number == null ? 0 : Integer.parseInt(number); }
                    catch (NumberFormatException ignored) { data.seriesNumber = 0; }
                }
                if ("coverpage".equals(tag) && titleInfoDepth > 0) coverPageDepth = depth;
                if ("image".equals(tag) && coverPageDepth > 0) {
                    String coverImageHref = attribute(parser, XLINK_NS, "href");
                    if (coverImageHref == null) coverImageHref = attribute(parser, "href");
                    coverHref = stripHash(coverImageHref);
                }

                if ("binary".equals(tag)) {
                    activeBinaryId = attribute(parser, "id");
                    String mimeType = attribute(parser, "content-type");
                    if (activeBinaryId != null) {
                        binary = new BinaryWriter(imageDir, activeBinaryId, mimeType);
                        if (mimeType != null) data.imageMimeTypes.put(activeBinaryId, mimeType);
                    }
                    inBinary = true;
                }

                if (titleInfoDepth > 0 && captureTag == null && isMetadataTag(tag)) {
                    captureTag = tag;
                    captureDepth = depth;
                    captured.setLength(0);
                }

                if (bodyDepth > 0) {
                    if ("section".equals(tag)) {
                        if (sectionDepth == 0) {
                            html = new StringBuilder(2048);
                            topSectionDepth = depth;
                            sectionTitle.setLength(0);
                            topSectionIndex = data.sectionsHtml.size();
                        }
                        sectionDepth++;
                        appendOpenTag(html, "section", parser, data);
                    } else if (sectionDepth > 0) {
                        if ("title".equals(tag) && sectionDepth == 1) readingSectionTitle = true;
                        if (html != null) appendOpenTag(html, tag, parser, data);
                        if ("image".equals(tag)) {
                            String href = attribute(parser, XLINK_NS, "href");
                            if (href == null) href = attribute(parser, "href");
                            String id = stripHash(href);
                        }
                    }
                }
            } else if (event == XmlPullParser.TEXT || event == XmlPullParser.CDSECT) {
                String text = parser.getText();
                if (text != null) {
                    if (inBinary && binary != null) binary.writeBase64(text);
                    else if (captureTag != null && parser.getDepth() >= captureDepth) captured.append(text);
                    else if (bodyDepth > 0 && html != null && sectionDepth > 0) {
                        if (readingSectionTitle) sectionTitle.append(text);
                        html.append(escapeHtml(text));
                    }
                }
            } else if (event == XmlPullParser.END_TAG) {
                String tag = parser.getName().toLowerCase(Locale.ROOT);
                int depth = parser.getDepth();

                if (captureTag != null && depth == captureDepth && captureTag.equals(tag)) {
                    String value = captured.toString().trim();
                    applyMetadata(data, currentAuthor, captureTag, value, metadataText);
                    captureTag = null;
                    captureDepth = -1;
                }
                if ("author".equals(tag) && currentAuthor != null && depth == authorDepth) {
                    String name = joinNonEmpty(currentAuthor.getName(), metadataText.remove("author-middle"), currentAuthor.getSortName());
                    if (!name.trim().isEmpty()) {
                        currentAuthor.setName(name.trim());
                        data.book.getAuthors().add(currentAuthor);
                    }
                    currentAuthor = null;
                    authorDepth = 0;
                }
                if ("sequence".equals(tag) && depth == sequenceDepth) sequenceDepth = 0;
                if ("coverpage".equals(tag) && depth == coverPageDepth) coverPageDepth = 0;

                if (inBinary && "binary".equals(tag)) {
                    if (binary != null) {
                        File image = binary.finish();
                        if (image != null) data.images.put(activeBinaryId, image);
                        if (activeBinaryId != null && activeBinaryId.equals(coverHref) && image != null) {
                            data.coverImageId = activeBinaryId;
                            data.book.setCoverPathOrUri(image.getAbsolutePath());
                        }
                        binary = null;
                    }
                    activeBinaryId = null;
                    inBinary = false;
                }

                if (bodyDepth > 0 && sectionDepth > 0 && html != null) {
                    if ("section".equals(tag)) {
                        html.append("</section>");
                        sectionDepth--;
                        if (sectionDepth == 0) {
                            data.sectionsHtml.add(html.toString());
                            String title = sectionTitle.toString().replaceAll("\\s+", " ").trim();
                            data.tocItems.add(new TocItem(title.isEmpty() ? "Раздел " + (topSectionIndex + 1) : title,
                                    "", topSectionIndex, 0));
                            html = null;
                        }
                    } else {
                        if ("title".equals(tag) && sectionDepth == 1) readingSectionTitle = false;
                        appendCloseTag(html, tag);
                    }
                }
                if ("body".equals(tag) && depth == bodyDepth) bodyDepth = 0;
                if ("title-info".equals(tag) && depth == titleInfoDepth) titleInfoDepth = 0;
            }
            event = parser.next();
        }
        if (binary != null) binary.close();
    }

    private static boolean isMetadataTag(String tag) {
        switch (tag) {
            case "book-title": case "first-name": case "middle-name": case "last-name": case "nickname":
            case "home-page": case "email": case "genre": case "lang": case "src-lang": case "annotation":
            case "publisher": case "book-name": case "date": case "id": case "sequence": return true;
            default: return false;
        }
    }

    private static void applyMetadata(Fb2Data data, Author author, String tag, String value, Map<String, String> temporary) {
        if (author != null) {
            if ("first-name".equals(tag)) author.setName(value);
            else if ("middle-name".equals(tag)) temporary.put("author-middle", value);
            else if ("last-name".equals(tag)) author.setSortName(value);
            else if ("nickname".equals(tag) && (author.getName() == null || author.getName().isEmpty())) author.setName(value);
            return;
        }
        switch (tag) {
            case "book-title": data.book.setTitle(value); break;
            case "annotation": data.book.setDescription(value); break;
            case "genre": if (!value.isEmpty()) { data.genres.add(value); data.book.setGenre(join(data.genres, ", ")); } break;
            case "lang": data.book.setLanguage(value); break;
            case "publisher": data.book.setPublisher(value); break;
            case "date":
                if (value.matches(".*\\b\\d{4}\\b.*")) {
                    java.util.regex.Matcher year = java.util.regex.Pattern.compile("\\b(1[0-9]{3}|2[0-9]{3})\\b").matcher(value);
                    if (year.find()) try { data.book.setPublicationYear(Integer.parseInt(year.group(1))); } catch (NumberFormatException ignored) { }
                }
                break;
        }
    }

    private static void appendOpenTag(StringBuilder out, String tag, XmlPullParser parser, Fb2Data data) {
        if (out == null) return;
        switch (tag) {
            case "p": out.append("<p>"); break;
            case "title": out.append("<h2>"); break;
            case "subtitle": out.append("<h3>"); break;
            case "strong": case "b": out.append("<strong>"); break;
            case "emphasis": case "i": out.append("<em>"); break;
            case "strikethrough": out.append("<s>"); break;
            case "sub": out.append("<sub>"); break;
            case "sup": out.append("<sup>"); break;
            case "code": out.append("<code>"); break;
            case "poem": out.append("<div class=\"poem\">"); break;
            case "stanza": out.append("<div class=\"stanza\">"); break;
            case "v": out.append("<div class=\"verse\">"); break;
            case "text-author": out.append("<div class=\"text-author\">"); break;
            case "epigraph": case "cite": out.append("<blockquote>"); break;
            case "empty-line": out.append("<br/>"); break;
            case "a":
                String href = attribute(parser, XLINK_NS, "href");
                if (href == null) href = attribute(parser, "href");
                out.append("<a");
                if (href != null && isSafeHref(href)) out.append(" href=\"").append(escapeAttribute(href)).append("\"");
                out.append(">");
                break;
            case "image":
                String imageHref = attribute(parser, XLINK_NS, "href");
                if (imageHref == null) imageHref = attribute(parser, "href");
                String id = stripHash(imageHref);
                if (id != null) out.append("<img src=\"fb2-image://").append(escapeAttribute(id)).append("\" alt=\"\"/>");
                break;
            case "section": out.append("<section>"); break;
            case "table": out.append("<table>"); break;
            case "tr": out.append("<tr>"); break;
            case "td": out.append("<td>"); break;
            case "th": out.append("<th>"); break;
            case "ul": out.append("<ul>"); break;
            case "ol": out.append("<ol>"); break;
            case "li": out.append("<li>"); break;
            case "br": out.append("<br/>"); break;
            default: break; // Unknown FB2 tags are omitted, their text and children remain.
        }
    }

    private static void appendCloseTag(StringBuilder out, String tag) {
        switch (tag) {
            case "p": out.append("</p>"); break;
            case "title": out.append("</h2>"); break;
            case "subtitle": out.append("</h3>"); break;
            case "strong": case "b": out.append("</strong>"); break;
            case "emphasis": case "i": out.append("</em>"); break;
            case "strikethrough": out.append("</s>"); break;
            case "sub": out.append("</sub>"); break;
            case "sup": out.append("</sup>"); break;
            case "code": out.append("</code>"); break;
            case "poem": case "stanza": case "v": case "text-author": out.append("</div>"); break;
            case "epigraph": case "cite": out.append("</blockquote>"); break;
            case "a": out.append("</a>"); break;
            case "table": out.append("</table>"); break;
            case "tr": out.append("</tr>"); break;
            case "td": out.append("</td>"); break;
            case "th": out.append("</th>"); break;
            case "ul": out.append("</ul>"); break;
            case "ol": out.append("</ol>"); break;
            case "li": out.append("</li>"); break;
            default: break;
        }
    }

    private static String attribute(XmlPullParser parser, String name) {
        String value = parser.getAttributeValue(null, name);
        if (value != null) return value;
        for (int i = 0; i < parser.getAttributeCount(); i++) if (name.equals(parser.getAttributeName(i))) return parser.getAttributeValue(i);
        return null;
    }

    private static String attribute(XmlPullParser parser, String namespace, String name) {
        String value = parser.getAttributeValue(namespace, name);
        return value != null ? value : attribute(parser, name);
    }

    private static String stripHash(String href) { return href != null && href.startsWith("#") ? href.substring(1) : href; }
    private static boolean isSafeHref(String href) { return href.startsWith("#") || href.startsWith("http://") || href.startsWith("https://") || href.startsWith("mailto:"); }
    private static String escapeAttribute(String value) { return escapeHtml(value).replace("\"", "&quot;"); }
    private static String escapeHtml(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    private static String join(List<String> values, String delimiter) {
        StringBuilder result = new StringBuilder();
        for (String value : values) if (value != null && !value.trim().isEmpty()) { if (result.length() > 0) result.append(delimiter); result.append(value.trim()); }
        return result.toString();
    }
    private static String joinNonEmpty(String... values) {
        StringBuilder result = new StringBuilder();
        for (String value : values) if (value != null && !value.trim().isEmpty()) { if (result.length() > 0) result.append(' '); result.append(value.trim()); }
        return result.toString();
    }

    private static final class BinaryWriter {
        private final File file;
        private final OutputStream output;
        private final ByteArrayOutputStream carry = new ByteArrayOutputStream(4);
        private long written;
        private boolean failed;

        BinaryWriter(File dir, String id, String mimeType) throws Exception {
            String safe = id.replaceAll("[^A-Za-z0-9._-]", "_");
            String extension = "image/png".equalsIgnoreCase(mimeType) ? ".png"
                    : "image/gif".equalsIgnoreCase(mimeType) ? ".gif"
                    : "image/webp".equalsIgnoreCase(mimeType) ? ".webp" : ".jpg";
            file = new File(dir, safe + extension);
            output = new FileOutputStream(file);
        }

        void writeBase64(String text) {
            if (failed) return;
            try {
                String compact = text.replaceAll("\\s", "");
                int offset = 0;
                if (carry.size() > 0) {
                    byte[] previous = carry.toByteArray();
                    int needed = 4 - previous.length;
                    int take = Math.min(needed, compact.length());
                    for (int i = 0; i < take; i++) carry.write(compact.charAt(i));
                    offset += take;
                    if (carry.size() == 4) { writeDecoded(carry.toByteArray()); carry.reset(); }
                }
                int complete = ((compact.length() - offset) / 4) * 4;
                if (complete > 0) writeDecoded(compact.substring(offset, offset + complete).getBytes(StandardCharsets.US_ASCII));
                for (int i = offset + complete; i < compact.length(); i++) carry.write(compact.charAt(i));
            } catch (Exception e) { failed = true; }
        }

        private void writeDecoded(byte[] encoded) throws Exception {
            byte[] decoded = Base64.decode(encoded, Base64.DEFAULT);
            written += decoded.length;
            if (written > MAX_BINARY_BYTES) throw new IllegalArgumentException("Встроенное изображение FB2 слишком велико");
            output.write(decoded);
        }

        File finish() throws Exception {
            try {
                if (carry.size() > 0) writeDecoded(carry.toByteArray());
                output.close();
                return !failed && written > 0 ? file : null;
            } catch (Exception e) { output.close(); file.delete(); throw e; }
        }

        void close() { try { output.close(); } catch (Exception ignored) { } }
    }
}
