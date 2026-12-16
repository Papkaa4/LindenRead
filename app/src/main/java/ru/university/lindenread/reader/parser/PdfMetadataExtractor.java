package ru.university.lindenread.reader.parser;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ru.university.lindenread.data.storage.CoverCacheManager;
import ru.university.lindenread.domain.model.Book;

/** Extracts data exposed by Android's PdfRenderer and best-effort plain PDF Info fields. */
public final class PdfMetadataExtractor {
    public static final class PdfData {
        public final Book book = new Book();
        public int pageCount;
    }

    private PdfMetadataExtractor() { }

    public static PdfData extract(Context context, Uri uri) throws Exception {
        PdfData data = new PdfData();
        try (ParcelFileDescriptor descriptor = openDescriptor(context, uri);
             PdfRenderer renderer = new PdfRenderer(descriptor)) {
            data.pageCount = renderer.getPageCount();
            if (data.pageCount > 0) {
                try (PdfRenderer.Page page = renderer.openPage(0)) {
                    float scale = Math.min(1.5f, Math.min(720f / page.getWidth(), 1080f / page.getHeight()));
                    scale = Math.max(0.1f, scale);
                    int width = Math.max(1, Math.round(page.getWidth() * scale));
                    int height = Math.max(1, Math.round(page.getHeight() * scale));
                    Bitmap cover = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                    try {
                        page.render(cover, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        data.book.setCoverPathOrUri(CoverCacheManager.saveCoverBitmap(context, cover,
                                "pdf-" + Integer.toHexString(uri.toString().hashCode())));
                    } finally {
                        cover.recycle();
                    }
                }
            }
        }
        extractPlainInfoFields(context, uri, data.book);
        return data;
    }

    private static ParcelFileDescriptor openDescriptor(Context context, Uri uri) throws Exception {
        if ("file".equalsIgnoreCase(uri.getScheme())) return ParcelFileDescriptor.open(new File(uri.getPath()), ParcelFileDescriptor.MODE_READ_ONLY);
        if (uri.getScheme() == null) return ParcelFileDescriptor.open(new File(uri.toString()), ParcelFileDescriptor.MODE_READ_ONLY);
        ParcelFileDescriptor descriptor = context.getContentResolver().openFileDescriptor(uri, "r");
        if (descriptor == null) throw new IllegalStateException("Не удалось открыть PDF");
        return descriptor;
    }

    /** Reads a bounded prefix and extracts only literal Info dictionary values; compressed/encrypted metadata is omitted. */
    private static void extractPlainInfoFields(Context context, Uri uri, Book book) {
        final int maxBytes = 8 * 1024 * 1024;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            if (input == null) return;
            byte[] ring = new byte[maxBytes];
            byte[] chunk = new byte[8192];
            long total = 0;
            int read;
            while ((read = input.read(chunk)) > 0) {
                int start = (int) (total % maxBytes);
                int first = Math.min(read, maxBytes - start);
                System.arraycopy(chunk, 0, ring, start, first);
                if (first < read) System.arraycopy(chunk, first, ring, 0, read - first);
                total += read;
            }
            int count = (int) Math.min(total, maxBytes);
            byte[] tail = new byte[count];
            int start = total > maxBytes ? (int) (total % maxBytes) : 0;
            int first = Math.min(count, maxBytes - start);
            System.arraycopy(ring, start, tail, 0, first);
            if (first < count) System.arraycopy(ring, 0, tail, first, count - first);
            String content = new String(tail, java.nio.charset.StandardCharsets.ISO_8859_1);
            String info = findInfoDictionary(content);
            if (info == null) return;
            String title = findPdfString(info, "Title");
            String author = findPdfString(info, "Author");
            String subject = findPdfString(info, "Subject");
            String creationDate = findPdfString(info, "CreationDate");
            if (title != null) book.setTitle(title);
            if (author != null) {
                ru.university.lindenread.domain.model.Author pdfAuthor = new ru.university.lindenread.domain.model.Author();
                pdfAuthor.setName(author);
                book.getAuthors().add(pdfAuthor);
            }
            if (subject != null) book.setDescription(subject);
            if (creationDate != null) {
                Matcher year = Pattern.compile("(1[5-9]\\d{2}|20\\d{2}|21\\d{2})").matcher(creationDate);
                if (year.find()) book.setPublicationYear(Integer.parseInt(year.group(1)));
            }
        } catch (Exception ignored) { }
    }

    private static String findInfoDictionary(String pdf) {
        int trailerAt = pdf.lastIndexOf("trailer");
        int dictionaryStart = trailerAt >= 0 ? pdf.indexOf("<<", trailerAt) : -1;
        String trailer = dictionaryStart >= 0 ? readDictionary(pdf, dictionaryStart) : null;
        if (trailer == null) return null;
        Matcher reference = Pattern.compile("/Info\\s+(\\d+)\\s+(\\d+)\\s+R").matcher(trailer);
        if (!reference.find()) {
            Matcher direct = Pattern.compile("/Info\\s*(<<)").matcher(trailer);
            return direct.find() ? readDictionary(trailer, direct.start(1)) : null;
        }
        String objectHeader = reference.group(1) + "\\s+" + reference.group(2) + "\\s+obj\\b";
        Matcher object = Pattern.compile(objectHeader).matcher(pdf);
        String found = null;
        while (object.find()) found = readDictionary(pdf, pdf.indexOf("<<", object.end()));
        return found;
    }

    private static String readDictionary(String source, int start) {
        if (start < 0 || start + 1 >= source.length() || !source.startsWith("<<", start)) return null;
        int depth = 0;
        for (int i = start; i < source.length() - 1; i++) {
            if (source.charAt(i) == '(') {
                i++;
                boolean escaped = false;
                while (i < source.length()) {
                    char c = source.charAt(i++);
                    if (escaped) escaped = false;
                    else if (c == '\\') escaped = true;
                    else if (c == ')') break;
                }
                i--;
                continue;
            }
            if (source.startsWith("<<", i)) { depth++; i++; }
            else if (source.startsWith(">>", i)) {
                depth--; i++;
                if (depth == 0) return source.substring(start, i + 1);
            }
        }
        return null;
    }

    private static String findPdfString(String document, String key) {
        Matcher matcher = Pattern.compile("/" + key + "\\s*(\\((?:\\\\.|[^\\\\)])*\\)|<[0-9A-Fa-f\\s]+>)").matcher(document);
        String found = null;
        while (matcher.find()) found = decodePdfString(matcher.group(1));
        return found == null || found.trim().isEmpty() ? null : found.trim();
    }

    private static String decodePdfString(String raw) {
        try {
            if (raw.startsWith("<")) {
                String hex = raw.substring(1, raw.length() - 1).replaceAll("\\s", "");
                if ((hex.length() & 1) != 0) hex += "0";
                byte[] bytes = new byte[hex.length() / 2];
                for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
                if (bytes.length >= 2 && bytes[0] == (byte) 0xfe && bytes[1] == (byte) 0xff)
                    return new String(bytes, 2, bytes.length - 2, java.nio.charset.StandardCharsets.UTF_16BE);
                return new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);
            }
            String value = raw.substring(1, raw.length() - 1);
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < value.length(); i++) {
                char c = value.charAt(i);
                if (c == '\\' && i + 1 < value.length()) {
                    char escaped = value.charAt(++i);
                    if (escaped == 'n') out.append('\n'); else if (escaped == 'r') out.append('\r');
                    else if (escaped == 't') out.append('\t'); else if (escaped == 'b') out.append('\b'); else if (escaped == 'f') out.append('\f');
                    else if (escaped == '\r' || escaped == '\n') { if (escaped == '\r' && i + 1 < value.length() && value.charAt(i + 1) == '\n') i++; }
                    else if (escaped >= '0' && escaped <= '7') {
                        int octal = escaped - '0', digits = 1;
                        while (digits < 3 && i + 1 < value.length() && value.charAt(i + 1) >= '0' && value.charAt(i + 1) <= '7') { octal = octal * 8 + (value.charAt(++i) - '0'); digits++; }
                        out.append((char) octal);
                    } else out.append(escaped);
                } else out.append(c);
            }
            return out.toString();
        } catch (Exception ignored) { return null; }
    }
}
