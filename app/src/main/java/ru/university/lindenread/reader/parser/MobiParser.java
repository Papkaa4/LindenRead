package ru.university.lindenread.reader.parser;

import android.content.Context;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.TocItem;

/** Reader for unencrypted MOBI7/PalmDOC Palm Database books. */
public final class MobiParser {
    private static final int MAX_INPUT_BYTES = 128 * 1024 * 1024;
    private static final int MAX_TEXT_BYTES = 64 * 1024 * 1024;
    private static final int MAX_RECORDS = 100_000;

    public static final class MobiData {
        public final Book book = new Book();
        public final List<String> textChunks = new ArrayList<>();
        public final List<TocItem> tocItems = new ArrayList<>();
        public final Map<Integer, File> images = new LinkedHashMap<>();
        public final Map<Integer, String> imageMimeTypes = new LinkedHashMap<>();
        public String format = "MOBI7";
        public int mobiVersion;
        public int compression;
    }

    private MobiParser() { }

    public static MobiData parseMobi(Context context, Uri uri) throws Exception {
        if (context == null || uri == null) throw new IllegalArgumentException("MOBI URI is required");
        byte[] file;
        try (InputStream input = context.getContentResolver().openInputStream(uri);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) throw new IllegalStateException("Не удалось открыть MOBI-файл");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                if ((long) output.size() + read > MAX_INPUT_BYTES) throw new IllegalArgumentException("MOBI-файл превышает допустимый размер 128 МБ");
                output.write(buffer, 0, read);
            }
            file = output.toByteArray();
        }
        return parseBytes(context, uri, file);
    }

    /** Package-visible entry for format unit tests. */
    static MobiData parseBytes(Context context, Uri uri, byte[] file) throws Exception {
        if (file == null || file.length < 86) throw new IllegalArgumentException("Файл слишком мал и не является корректной PDB/MOBI-книгой");
        if (!asciiEquals(file, 60, "BOOKMOBI") && !asciiEquals(file, 60, "TEXtREAd"))
            throw new IllegalArgumentException("Не найден тип Palm Database BOOKMOBI/TEXtREAd");
        int recordCount = u16(file, 76);
        if (recordCount < 2 || recordCount > MAX_RECORDS || 78L + (long) recordCount * 8 > file.length)
            throw new IllegalArgumentException("Повреждён список записей Palm Database");
        int[] offsets = new int[recordCount + 1];
        for (int i = 0; i < recordCount; i++) {
            long offset = u32(file, 78 + i * 8);
            if (offset < 78L + (long) recordCount * 8 || offset >= file.length || (i > 0 && offset <= offsets[i - 1]))
                throw new IllegalArgumentException("Повреждён offset записи PDB №" + i);
            offsets[i] = (int) offset;
        }
        offsets[recordCount] = file.length;
        int record0 = offsets[0];
        int record0End = offsets[1];
        if (record0End - record0 < 24 || !asciiEquals(file, record0 + 16, "MOBI"))
            throw new IllegalArgumentException("В первой записи PalmDB отсутствует заголовок MOBI");

        MobiData data = new MobiData();
        data.compression = u16(file, record0);
        int textLength = checkedInt(u32(file, record0 + 4), "длина текста");
        int textRecordCount = u16(file, record0 + 8);
        int encryption = u16(file, record0 + 12);
        int mobiHeaderLength = checkedInt(u32(file, record0 + 20), "длина MOBI-заголовка");
        if (mobiHeaderLength < 24 || (long) record0 + 16 + mobiHeaderLength > record0End)
            throw new IllegalArgumentException("Повреждена длина заголовка MOBI");
        data.mobiVersion = mobiHeaderLength >= 0x6c ? checkedInt(u32(file, record0 + 0x68), "версия MOBI") : 0;
        if (data.mobiVersion >= 8) throw new UnsupportedOperationException("KF8/MOBI8 пока не поддерживается. Откройте MOBI7-файл без DRM.");
        if (data.mobiVersion < 1 || data.mobiVersion > 6)
            throw new UnsupportedOperationException("Поддерживаются только книги MOBI7 (версии формата 1–6); обнаружена версия " + data.mobiVersion);
        if (encryption != 0) throw new UnsupportedOperationException("Зашифрованные MOBI/DRM-книги не поддерживаются");
        if (textLength < 0 || textLength > MAX_TEXT_BYTES || textRecordCount <= 0 || textRecordCount > recordCount - 1)
            throw new IllegalArgumentException("Недопустимые длина текста или количество текстовых записей MOBI");
        if (data.compression == 0x4448) throw new UnsupportedOperationException("MOBI использует сжатие HUFF/CDIC, которое пока не поддерживается. Нужна книга с PalmDOC/uncompressed compression.");
        if (data.compression != 1 && data.compression != 2)
            throw new UnsupportedOperationException("Не поддерживается тип сжатия MOBI: " + data.compression);
        int extraDataFlags = mobiHeaderLength >= 228 ? u16(file, record0 + 242) : 0;
        if (extraDataFlags != 0)
            throw new UnsupportedOperationException("В MOBI7 есть дополнительные данные в конце текстовых записей (Extra Data Flags=0x"
                    + Integer.toHexString(extraDataFlags) + "); этот вариант пока не поддерживается.");

        parseMetadata(file, record0, record0End, mobiHeaderLength, data);
        extractImages(context, uri, file, offsets, recordCount, record0, record0End, mobiHeaderLength, data);

        int encodingCode = mobiHeaderLength >= 16 ? checkedInt(u32(file, record0 + 16 + 12), "кодировка") : 1252;
        Charset charset = charsetFor(encodingCode);
        ByteArrayOutputStream text = new ByteArrayOutputStream(Math.min(textLength, 1024 * 1024));
        for (int record = 1; record <= textRecordCount; record++) {
            int from = offsets[record], to = offsets[record + 1];
            byte[] decoded = data.compression == 1 ? slice(file, from, to) : decompressPalmDoc(file, from, to, MAX_TEXT_BYTES - text.size());
            if ((long) text.size() + decoded.length > MAX_TEXT_BYTES) throw new IllegalArgumentException("Распакованный текст MOBI превышает 64 МБ");
            text.write(decoded);
        }
        byte[] decodedText = text.toByteArray();
        if (textLength > 0 && decodedText.length > textLength) {
            byte[] clipped = new byte[textLength];
            System.arraycopy(decodedText, 0, clipped, 0, textLength);
            decodedText = clipped;
        }
        String html = new String(decodedText, charset);
        html = html.replace("\u0000", "");
        html = mapImageReferences(html, data.images);
        splitHtml(html, data);
        if (data.textChunks.isEmpty()) throw new IllegalArgumentException("В MOBI нет читаемого текста");
        if (data.book.getTitle() == null || data.book.getTitle().trim().isEmpty()) data.book.setTitle(pdbName(file));
        if (data.book.getAuthors().size() > 0) {
            StringBuilder names = new StringBuilder();
            for (Author author : data.book.getAuthors()) { if (names.length() > 0) names.append(", "); names.append(author.getName()); }
            data.book.setSubtitle(names.toString());
        }
        return data;
    }

    private static void parseMetadata(byte[] bytes, int start, int end, int headerLength, MobiData data) {
        long exthFlags = headerLength >= 0x70 ? u32(bytes, start + 16 + 0x70) : 0;
        int exth = start + 16 + headerLength;
        if ((exthFlags & 0x40) == 0 || exth + 12 > end || !asciiEquals(bytes, exth, "EXTH")) return;
        int totalLength = checkedInt(u32(bytes, exth + 4), "EXTH length");
        int count = checkedInt(u32(bytes, exth + 8), "EXTH record count");
        if (totalLength < 12 || exth + (long) totalLength > end || count > 10000) return;
        int p = exth + 12;
        for (int i = 0; i < count && p + 8 <= exth + totalLength; i++) {
            int type = checkedInt(u32(bytes, p), "EXTH type");
            int length = checkedInt(u32(bytes, p + 4), "EXTH length");
            if (length < 8 || p + (long) length > exth + totalLength) return;
            String value = new String(bytes, p + 8, length - 8, StandardCharsets.UTF_8).replace("\u0000", "").trim();
            if (!value.isEmpty()) {
                if (type == 100) { Author author = new Author(); author.setName(value); data.book.getAuthors().add(author); }
                else if (type == 101) data.book.setPublisher(value);
                else if (type == 103) data.book.setDescription(value);
                else if (type == 105) data.book.setGenre(value);
                else if (type == 503) data.book.setTitle(value);
                else if (type == 524) data.book.setLanguage(value);
                else if (type == 106) {
                    java.util.regex.Matcher year = java.util.regex.Pattern.compile("(1[5-9]\\d{2}|20\\d{2}|21\\d{2})").matcher(value);
                    if (year.find()) data.book.setPublicationYear(Integer.parseInt(year.group(1)));
                }
                else if (type == 501) data.book.setSeriesName(value);
                else if (type == 502) {
                    try { data.book.setSeriesNumber((int) Math.round(Double.parseDouble(value))); }
                    catch (NumberFormatException ignored) { }
                }
            }
            p += length;
        }
    }

    private static void extractImages(Context context, Uri uri, byte[] bytes, int[] offsets, int count,
                                      int record0, int record0End, int headerLength, MobiData data) throws Exception {
        long firstImageValue = headerLength >= 0x70 ? u32(bytes, record0 + 0x6c) : 0xffffffffL;
        int firstImage = firstImageValue == 0xffffffffL || firstImageValue > Integer.MAX_VALUE ? -1 : (int) firstImageValue;
        int lastImage = headerLength >= 0xbe ? u16(bytes, record0 + 0xba) : -1;
        if (firstImage < 0 || firstImage >= count || lastImage < firstImage || lastImage >= count) return;
        if (context == null || uri == null) return;
        File directory = new File(context.getFilesDir(), "book_assets/mobi/" + Integer.toHexString(uri.toString().hashCode()));
        if (!directory.exists() && !directory.mkdirs()) return;
        for (int record = firstImage; record <= lastImage; record++) {
            int from = offsets[record], to = offsets[record + 1];
            String mime = imageMime(bytes, from, to);
            if (mime == null) continue;
            String ext = "image/png".equals(mime) ? ".png" : "image/gif".equals(mime) ? ".gif" : ".jpg";
            File image = new File(directory, "record-" + record + ext);
            try (FileOutputStream output = new FileOutputStream(image)) { output.write(bytes, from, to - from); }
            data.images.put(record, image);
            data.imageMimeTypes.put(record, mime);
        }
        int exth = record0 + 16 + headerLength;
        if (exth + 12 <= record0End && asciiEquals(bytes, exth, "EXTH")) {
            int total = checkedInt(u32(bytes, exth + 4), "EXTH length");
            int records = checkedInt(u32(bytes, exth + 8), "EXTH count");
            int p = exth + 12;
            for (int i = 0; i < records && p + 8 <= exth + total; i++) {
                int type = checkedInt(u32(bytes, p), "EXTH type");
                int length = checkedInt(u32(bytes, p + 4), "EXTH record length");
                if (length < 8 || p + (long) length > exth + total) break;
                if (type == 201 && length >= 12) {
                    int relativeImageIndex = checkedInt(u32(bytes, p + 8), "cover image index");
                    int absoluteRecord = firstImage + relativeImageIndex;
                    if (data.images.containsKey(absoluteRecord)) data.book.setCoverPathOrUri(data.images.get(absoluteRecord).getAbsolutePath());
                }
                p += length;
            }
        }
    }

    private static byte[] decompressPalmDoc(byte[] input, int start, int end, int maxOutput) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream(Math.min(4096, Math.max(0, maxOutput)));
        int p = start;
        while (p < end) {
            int value = input[p++] & 0xff;
            if (value == 0) output.write(0);
            else if (value <= 8) {
                if (p + value > end) throw new IllegalArgumentException("Повреждён блок PalmDOC literal run");
                output.write(input, p, value); p += value;
            } else if (value <= 0x7f) output.write(value);
            else if (value <= 0xbf) {
                if (p >= end) throw new IllegalArgumentException("Повреждена пара ссылок PalmDOC");
                int next = input[p++] & 0xff;
                int distance = ((value & 0x3f) << 5) | (next >> 3);
                int length = (next & 7) + 3;
                if (distance <= 0 || distance > output.size()) throw new IllegalArgumentException("Недопустимая обратная ссылка PalmDOC");
                byte[] current = output.toByteArray();
                for (int i = 0; i < length; i++) output.write(current[current.length - distance + i % distance]);
            } else { output.write(' '); output.write(value ^ 0x80); }
            if (output.size() > maxOutput || output.size() > MAX_TEXT_BYTES) throw new IllegalArgumentException("PalmDOC превысил допустимый размер распаковки");
        }
        return output.toByteArray();
    }

    private static Charset charsetFor(int code) throws Exception {
        if (code == 65001) return StandardCharsets.UTF_8;
        if (code == 1252) return Charset.forName("windows-1252");
        if (code == 1200) return StandardCharsets.UTF_16LE;
        throw new UnsupportedOperationException("Кодировка MOBI " + code + " не поддерживается");
    }

    private static String mapImageReferences(String html, Map<Integer, File> images) {
        Pattern image = Pattern.compile("(?is)<img\\b([^>]*?)recindex\\s*=\\s*['\\\"]?0*(\\d+)['\\\"]?([^>]*)>");
        Matcher matcher = image.matcher(html);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            String tag = matcher.group();
            try {
                int record = Integer.parseInt(matcher.group(2));
                if (images.containsKey(record)) {
                    tag = tag.replace(matcher.group(0), "<img src=\"mobi-image://" + record + "\"/>");
                }
            } catch (NumberFormatException ignored) { }
            matcher.appendReplacement(out, Matcher.quoteReplacement(tag));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static void splitHtml(String html, MobiData data) {
        Pattern headings = Pattern.compile("(?is)(?=<h[1-6][^>]*>|<mbp:pagebreak\\b)");
        String[] sections = headings.split(html);
        StringBuilder pending = new StringBuilder();
        for (String section : sections) {
            if (section.trim().isEmpty()) continue;
            if (pending.length() > 0 && pending.length() + section.length() > 120_000) {
                addChunk(pending.toString(), data); pending.setLength(0);
            }
            pending.append(section);
        }
        if (pending.length() > 0) addChunk(pending.toString(), data);
    }

    private static void addChunk(String value, MobiData data) {
        int index = data.textChunks.size();
        Matcher heading = Pattern.compile("(?is)<h[1-6][^>]*>(.*?)</h[1-6]>").matcher(value);
        String title = heading.find() ? heading.group(1).replaceAll("(?is)<[^>]+>", "").trim() : "Раздел " + (index + 1);
        data.tocItems.add(new TocItem(title, "", index, 0));
        data.textChunks.add(value);
    }

    private static String pdbName(byte[] bytes) { int n = 0; while (n < 32 && bytes[n] != 0) n++; return new String(bytes, 0, n, StandardCharsets.US_ASCII).trim(); }
    private static String imageMime(byte[] bytes, int start, int end) {
        if (end - start >= 8 && (bytes[start] & 0xff) == 0x89 && asciiEquals(bytes, start + 1, "PNG")) return "image/png";
        if (end - start >= 3 && (bytes[start] & 0xff) == 0xff && (bytes[start + 1] & 0xff) == 0xd8 && (bytes[start + 2] & 0xff) == 0xff) return "image/jpeg";
        if (end - start >= 6 && (asciiEquals(bytes, start, "GIF87a") || asciiEquals(bytes, start, "GIF89a"))) return "image/gif";
        return null;
    }
    private static byte[] slice(byte[] source, int from, int to) { byte[] out = new byte[to - from]; System.arraycopy(source, from, out, 0, out.length); return out; }
    private static boolean asciiEquals(byte[] bytes, int offset, String text) {
        if (offset < 0 || offset + text.length() > bytes.length) return false;
        for (int i = 0; i < text.length(); i++) if (bytes[offset + i] != (byte) text.charAt(i)) return false;
        return true;
    }
    private static int checkedInt(long value, String name) { if (value < 0 || value > Integer.MAX_VALUE) throw new IllegalArgumentException("Недопустимое значение MOBI: " + name); return (int) value; }
    private static int u16(byte[] b, int p) { if (p < 0 || p + 2 > b.length) throw new IllegalArgumentException("Обрезан заголовок MOBI"); return ((b[p] & 0xff) << 8) | (b[p + 1] & 0xff); }
    private static long u32(byte[] b, int p) { if (p < 0 || p + 4 > b.length) throw new IllegalArgumentException("Обрезан заголовок MOBI"); return ((long)(b[p]&255)<<24)|((long)(b[p+1]&255)<<16)|((long)(b[p+2]&255)<<8)|(b[p+3]&255L); }
}
