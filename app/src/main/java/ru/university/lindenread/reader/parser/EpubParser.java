package ru.university.lindenread.reader.parser;

import android.content.Context;
import android.net.Uri;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import ru.university.lindenread.data.storage.CoverCacheManager;
import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.TocItem;

public class EpubParser {

    public static class EpubData {
        public Book book = new Book();
        public String opfPath = "";
        public List<String> spineHrefs = new ArrayList<>();
        public Map<String, byte[]> htmlResources = new HashMap<>();
        public List<TocItem> tocItems = new ArrayList<>();
    }

    public static EpubData parseEpub(Context context, Uri uri) throws Exception {
        EpubData data = new EpubData();
        Map<String, byte[]> zipEntries = new HashMap<>();

        try (InputStream is = context.getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int len;
                    while ((len = zis.read(buffer)) > 0) {
                        baos.write(buffer, 0, len);
                    }
                    zipEntries.put(entry.getName(), baos.toByteArray());
                }
            }
        }

        // 1. Find container.xml
        byte[] containerBytes = zipEntries.get("META-INF/container.xml");
        String opfPath = "OEBPS/content.opf";
        if (containerBytes != null) {
            String containerXml = new String(containerBytes, StandardCharsets.UTF_8);
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(new StringReader(containerXml));
            int eventType = parser.getEventType();
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && "rootfile".equalsIgnoreCase(parser.getName())) {
                    String fullPath = parser.getAttributeValue(null, "full-path");
                    if (fullPath != null && !fullPath.isEmpty()) {
                        opfPath = fullPath;
                        break;
                    }
                }
                eventType = parser.next();
            }
        }
        data.opfPath = opfPath;

        // 2. Parse OPF file
        byte[] opfBytes = zipEntries.get(opfPath);
        if (opfBytes != null) {
            String opfXml = new String(opfBytes, StandardCharsets.UTF_8);
            parseOpfContent(context, opfXml, data, opfPath, zipEntries, uri.toString().hashCode() + "");
        }

        data.htmlResources = zipEntries;
        return data;
    }

    private static void parseOpfContent(Context context, String opfXml, EpubData data, String opfPath, Map<String, byte[]> zipEntries, String hash) throws Exception {
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(new StringReader(opfXml));

        String opfDir = "";
        int lastSlash = opfPath.lastIndexOf('/');
        if (lastSlash != -1) {
            opfDir = opfPath.substring(0, lastSlash + 1);
        }

        Map<String, String> manifestItems = new HashMap<>();
        List<String> spineIdRefs = new ArrayList<>();
        String coverHref = null;
        String legacyCoverId = null;
        String activeSeriesMetaId = null;
        String activeMetaProperty = null;
        String activeMetaName = null;
        String activeMetaId = null;
        String activeMetaRefines = null;
        Map<String, String> seriesNamesById = new HashMap<>();
        String seriesNumber = null;

        int eventType = parser.getEventType();
        String currentTag = "";
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                currentTag = parser.getName();
                if ("item".equalsIgnoreCase(currentTag)) {
                    String id = parser.getAttributeValue(null, "id");
                    String href = parser.getAttributeValue(null, "href");
                    String mediaType = parser.getAttributeValue(null, "media-type");
                    String properties = parser.getAttributeValue(null, "properties");

                    if (id != null && href != null) {
                        String fullHref = resolveHref(opfDir, href);
                        manifestItems.put(id, fullHref);

                        if ((properties != null && properties.contains("cover-image")) ||
                                (id != null && id.toLowerCase().contains("cover")) ||
                                (href != null && href.toLowerCase().contains("cover") && mediaType != null && mediaType.startsWith("image/"))) {
                            coverHref = fullHref;
                        }
                    }
                } else if ("itemref".equalsIgnoreCase(currentTag)) {
                    String idref = parser.getAttributeValue(null, "idref");
                    if (idref != null) {
                        spineIdRefs.add(idref);
                    }
                } else if ("meta".equalsIgnoreCase(currentTag)) {
                    String name = parser.getAttributeValue(null, "name");
                    String content = parser.getAttributeValue(null, "content");
                    String property = parser.getAttributeValue(null, "property");
                    String id = parser.getAttributeValue(null, "id");
                    String refines = parser.getAttributeValue(null, "refines");
                    String value = parser.getAttributeValue(null, "content");
                    activeMetaProperty = property;
                    activeMetaName = name;
                    activeMetaId = id;
                    activeMetaRefines = refines;
                    if ("cover".equalsIgnoreCase(name) && content != null) legacyCoverId = content;
                    if ("calibre:series".equalsIgnoreCase(name) && content != null) data.book.setSeriesName(content.trim());
                    if ("calibre:series_index".equalsIgnoreCase(name) && content != null) seriesNumber = content;
                    if ("belongs-to-collection".equalsIgnoreCase(property) && id != null) activeSeriesMetaId = id;
                    if ("group-position".equalsIgnoreCase(property) && refines != null && value != null) seriesNumber = value;
                    if (id != null && property == null && value != null) seriesNamesById.put(id, value.trim());
                }
            } else if (eventType == XmlPullParser.TEXT) {
                String text = parser.getText();
                if (text != null && !text.trim().isEmpty()) {
                    if ("dc:title".equalsIgnoreCase(currentTag) || "title".equalsIgnoreCase(currentTag)) {
                        data.book.setTitle(text.trim());
                    } else if ("dc:creator".equalsIgnoreCase(currentTag) || "creator".equalsIgnoreCase(currentTag)) {
                        String creator = text.trim();
                        if (!creator.isEmpty()) {
                            Author author = new Author();
                            author.setName(creator);
                            boolean duplicate = false;
                            for (Author existing : data.book.getAuthors()) if (creator.equalsIgnoreCase(existing.getName())) duplicate = true;
                            if (!duplicate) data.book.getAuthors().add(author);
                        }
                    } else if ("dc:description".equalsIgnoreCase(currentTag) || "description".equalsIgnoreCase(currentTag)) {
                        data.book.setDescription(text.trim());
                    } else if ("dc:publisher".equalsIgnoreCase(currentTag) || "publisher".equalsIgnoreCase(currentTag)) {
                        data.book.setPublisher(text.trim());
                    } else if ("dc:language".equalsIgnoreCase(currentTag) || "language".equalsIgnoreCase(currentTag)) {
                        data.book.setLanguage(text.trim());
                    } else if ("dc:subject".equalsIgnoreCase(currentTag) || "subject".equalsIgnoreCase(currentTag)) {
                        String existing = data.book.getGenre();
                        data.book.setGenre(existing == null || existing.isEmpty() ? text.trim() : existing + ", " + text.trim());
                    } else if ("dc:date".equalsIgnoreCase(currentTag) || "date".equalsIgnoreCase(currentTag)) {
                        data.book.setPublicationYear(parseYear(text));
                    } else if ("meta".equalsIgnoreCase(currentTag)) {
                        if ("belongs-to-collection".equalsIgnoreCase(activeMetaProperty) && activeMetaId != null) seriesNamesById.put(activeMetaId, text.trim());
                        else if ("group-position".equalsIgnoreCase(activeMetaProperty) && activeMetaRefines != null) seriesNumber = text.trim();
                        else if ("calibre:series".equalsIgnoreCase(activeMetaName)) data.book.setSeriesName(text.trim());
                        else if ("calibre:series_index".equalsIgnoreCase(activeMetaName)) seriesNumber = text.trim();
                    }
                }
            }
            eventType = parser.next();
        }

        if (legacyCoverId != null && manifestItems.containsKey(legacyCoverId)) coverHref = manifestItems.get(legacyCoverId);
        if (data.book.getSeriesName() == null && activeSeriesMetaId != null) data.book.setSeriesName(seriesNamesById.get(activeSeriesMetaId));
        if (seriesNumber != null) {
            try { data.book.setSeriesNumber((int) Math.round(Double.parseDouble(seriesNumber.trim()))); }
            catch (NumberFormatException ignored) { }
        }

        if (coverHref != null && zipEntries.containsKey(coverHref)) {
            byte[] coverBytes = zipEntries.get(coverHref);
            String coverPath = CoverCacheManager.saveCoverBytes(context, coverBytes, hash);
            if (coverPath != null) {
                data.book.setCoverPathOrUri(coverPath);
            }
        }

        for (String idref : spineIdRefs) {
            String href = manifestItems.get(idref);
            if (href != null) {
                data.spineHrefs.add(href);
                String title = "Глава " + (data.tocItems.size() + 1);
                data.tocItems.add(new TocItem(title, href, data.tocItems.size(), 0));
            }
        }
    }

    private static int parseYear(String value) {
        if (value == null) return 0;
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?:^|\\D)(1[5-9]\\d{2}|20\\d{2}|21\\d{2})(?:\\D|$)").matcher(value);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    private static String resolveHref(String baseDir, String href) {
        try {
            String decoded = URLDecoder.decode(href.replace("+", "%2B"), StandardCharsets.UTF_8.name());
            java.util.ArrayDeque<String> parts = new java.util.ArrayDeque<>();
            String joined = baseDir + decoded;
            for (String part : joined.split("/")) {
                if (part.isEmpty() || ".".equals(part)) continue;
                if ("..".equals(part)) { if (!parts.isEmpty()) parts.removeLast(); }
                else parts.addLast(part);
            }
            return String.join("/", parts);
        } catch (Exception ignored) { return baseDir + href; }
    }
}
