package ru.university.lindenread.reader.parser;

import static org.junit.Assert.*;

import android.content.Context;
import android.net.Uri;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;


@RunWith(AndroidJUnit4.class)
public class ReaderFormatsInstrumentedTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final Context testContext = InstrumentationRegistry.getInstrumentation().getContext();

    @Test public void parsesFb2MetadataStructureAndEmbeddedImages() throws Exception {
        File file = copyAsset("formats/reader-formats.fb2");
        Fb2Parser.Fb2Data parsed = Fb2Parser.parseFb2(context, Uri.fromFile(file));
        assertEquals("Nested & Ordered", parsed.book.getTitle());
        assertEquals(2, parsed.book.getAuthors().size());
        assertEquals("Ada Lovelace", parsed.book.getAuthors().get(0).getName());
        assertEquals("science_fiction", parsed.book.getGenre());
        assertEquals("en", parsed.book.getLanguage());
        assertEquals("Analytical Engines", parsed.seriesName);
        assertEquals(3, parsed.seriesNumber);
        assertNotNull(parsed.book.getDescription());
        assertTrue(parsed.images.containsKey("cover"));
        assertTrue(parsed.images.containsKey("inline"));
        assertTrue(parsed.book.getCoverPathOrUri().endsWith("cover.png"));
        android.graphics.Bitmap decodedCover = android.graphics.BitmapFactory.decodeFile(parsed.book.getCoverPathOrUri());
        assertNotNull(decodedCover);
        assertEquals(1, decodedCover.getWidth());
        decodedCover.recycle();
        assertEquals(2, parsed.sectionsHtml.size());
        String first = parsed.sectionsHtml.get(0);
        assertTrue(first.contains("<strong>bold</strong>"));
        assertTrue(first.contains("<em>italic</em>"));
        assertTrue(first.contains("fb2-image://inline"));
        assertTrue(first.contains("<blockquote>"));
        assertTrue(first.contains("First verse"));
        assertTrue(parsed.tocItems.get(0).getTitle().contains("First chapter"));
    }

    @Test public void parsesValidPalmDbMobi7PalmDocFixture() throws Exception {
        byte[] pdb;
        try (java.io.InputStream input = testContext.getAssets().open("formats/palmdoc-mobi7.mobi"); java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096]; int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            pdb = output.toByteArray();
        }
        MobiParser.MobiData parsed = MobiParser.parseBytes(null, null, pdb);
        assertEquals(6, parsed.mobiVersion);
        assertEquals("MOBI7", parsed.format);
        assertEquals("PalmDOC Fixture", parsed.book.getTitle());
        assertEquals(1, parsed.textChunks.size());
        assertTrue(parsed.textChunks.get(0).contains("Hello world!"));
        assertEquals(1, parsed.tocItems.size());
    }

    @Test public void rejectsKf8InsteadOfShowingBinaryAsText() throws Exception {
        byte[] pdb = makeMobi("<html><body>sample</body></html>".getBytes(StandardCharsets.UTF_8), 8, 1);
        try {
            MobiParser.parseBytes(null, null, pdb);
            fail("KF8 must report an explicit unsupported-format error");
        } catch (UnsupportedOperationException expected) {
            assertTrue(expected.getMessage().contains("KF8/MOBI8"));
        }
    }

    @Test public void rejectsHuffCdicWithReadableError() throws Exception {
        byte[] pdb = makeMobi("text".getBytes(StandardCharsets.UTF_8), 6, 0x4448);
        try {
            MobiParser.parseBytes(null, null, pdb);
            fail("HUFF/CDIC must not be interpreted as PalmDOC text");
        } catch (UnsupportedOperationException expected) {
            assertTrue(expected.getMessage().contains("HUFF/CDIC"));
        }
    }

    @Test public void rejectsDamagedPalmDatabase() throws Exception {
        try {
            MobiParser.parseBytes(null, null, new byte[] {1, 2, 3, 4});
            fail("A truncated Palm Database must fail");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("слишком мал"));
        }
    }

    private static byte[] makeMobi(byte[] text, int version, int compression) throws Exception {
        byte[] header = new byte[300];
        put16(header, 0, compression); put32(header, 4, text.length); put16(header, 8, 1); put16(header, 10, 4096); put16(header, 12, 0);
        put32(header, 20, 232); put32(header, 24, 2); System.arraycopy("MOBI".getBytes(StandardCharsets.US_ASCII), 0, header, 16, 4);
        put32(header, 28, 65001); put32(header, 0x68, version); put32(header, 0x6c, 0xffffffffL); put32(header, 0x80, 0x40);
        int exth = 16 + 232;
        System.arraycopy("EXTH".getBytes(StandardCharsets.US_ASCII), 0, header, exth, 4);
        byte[] title = "Fixture Book".getBytes(StandardCharsets.UTF_8);
        put32(header, exth + 4, 12 + 8 + title.length); put32(header, exth + 8, 1);
        put32(header, exth + 12, 503); put32(header, exth + 16, 8 + title.length); System.arraycopy(title, 0, header, exth + 20, title.length);
        int used = exth + 20 + title.length;
        byte[] palm = new byte[78 + 16 + header.length + text.length];
        System.arraycopy("Fixture Book".getBytes(StandardCharsets.US_ASCII), 0, palm, 0, 12);
        System.arraycopy("BOOKMOBI".getBytes(StandardCharsets.US_ASCII), 0, palm, 60, 8); put16(palm, 76, 2);
        int rec0 = 94; int rec1 = rec0 + header.length;
        put32(palm, 78, rec0); put32(palm, 86, rec1);
        System.arraycopy(header, 0, palm, rec0, header.length); System.arraycopy(text, 0, palm, rec1, text.length);
        // Drop the unused trailing part of the record-zero buffer while keeping record offsets contiguous.
        return java.util.Arrays.copyOf(palm, rec1 + text.length);
    }
    private File copyAsset(String name) throws Exception {
        File file = new File(context.getCacheDir(), name.substring(name.lastIndexOf('/') + 1));
        try (java.io.InputStream input = testContext.getAssets().open(name); FileOutputStream output = new FileOutputStream(file)) {
            byte[] buffer = new byte[4096]; int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        }
        return file;
    }
    private static void put16(byte[] b, int p, int v) { b[p]=(byte)(v>>>8); b[p+1]=(byte)v; }
    private static void put32(byte[] b, int p, long v) { b[p]=(byte)(v>>>24); b[p+1]=(byte)(v>>>16); b[p+2]=(byte)(v>>>8); b[p+3]=(byte)v; }
}
