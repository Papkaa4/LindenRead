package ru.university.lindenread;

import static org.junit.Assert.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import android.database.Cursor;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import ru.university.lindenread.reader.parser.DocxParser;
import ru.university.lindenread.reader.parser.EpubParser;
import ru.university.lindenread.reader.parser.PdfMetadataExtractor;
import ru.university.lindenread.data.db.AppDatabase;

@RunWith(AndroidJUnit4.class)
public class BookMetadataInstrumentedTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final java.util.List<File> temporaryFiles = new java.util.ArrayList<>();

    private File cacheFile(String name) {
        File cache = context.getCacheDir();
        if (!cache.exists() && !cache.mkdirs()) throw new IllegalStateException("Cannot create instrumentation cache directory");
        File file = new File(cache, name);
        temporaryFiles.add(file);
        return file;
    }

    @After public void cleanTemporaryFixtures() {
        for (File file : temporaryFiles) if (file.exists()) file.delete();
    }

    @Test public void epubOpfMetadataAuthorsSeriesAndCoverAreExtracted() throws Exception {
        byte[] png = createPng();
        File epub = cacheFile("metadata-fixture.epub");
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(epub))) {
            addStored(zip, "mimetype", "application/epub+zip".getBytes(StandardCharsets.US_ASCII));
            add(zip, "META-INF/container.xml", "<?xml version=\"1.0\"?><container xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\"><rootfiles><rootfile full-path=\"OPS/book.opf\" media-type=\"application/oebps-package+xml\"/></rootfiles></container>");
            add(zip, "OPS/book.opf", "<?xml version=\"1.0\"?><package xmlns=\"http://www.idpf.org/2007/opf\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\" version=\"3.0\"><metadata><dc:title>Fixture Book</dc:title><dc:creator>Author One</dc:creator><dc:creator>Author Two</dc:creator><dc:description>Book description</dc:description><dc:subject>Fantasy</dc:subject><dc:language>ru</dc:language><dc:publisher>Press</dc:publisher><dc:date>2021-05-01</dc:date><meta property=\"belongs-to-collection\" id=\"series-id\">Series Name</meta><meta property=\"group-position\" refines=\"#series-id\">3</meta></metadata><manifest><item id=\"cover-image\" href=\"cover.png\" media-type=\"image/png\" properties=\"cover-image\"/><item id=\"chapter\" href=\"chapter.xhtml\" media-type=\"application/xhtml+xml\"/></manifest><spine><itemref idref=\"chapter\"/></spine></package>");
            add(zip, "OPS/cover.png", png);
            add(zip, "OPS/chapter.xhtml", "<html><body><p>Chapter text</p></body></html>");
        }

        EpubParser.EpubData parsed = EpubParser.parseEpub(context, Uri.fromFile(epub));
        assertEquals("Fixture Book", parsed.book.getTitle());
        assertEquals(2, parsed.book.getAuthors().size());
        assertEquals("Book description", parsed.book.getDescription());
        assertEquals("Fantasy", parsed.book.getGenre());
        assertEquals("ru", parsed.book.getLanguage());
        assertEquals("Press", parsed.book.getPublisher());
        assertEquals(2021, parsed.book.getPublicationYear());
        assertEquals("Series Name", parsed.book.getSeriesName());
        assertEquals(3, parsed.book.getSeriesNumber());
        assertNotNull(parsed.book.getCoverPathOrUri());
        assertTrue(new File(parsed.book.getCoverPathOrUri()).exists());
        new File(parsed.book.getCoverPathOrUri()).delete();
    }

    @Test public void docxCorePropertiesAndEmbeddedThumbnailAreExtracted() throws Exception {
        File docx = cacheFile("metadata-fixture.docx");
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(docx))) {
            add(zip, "[Content_Types].xml", "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"xml\" ContentType=\"application/xml\"/></Types>");
            add(zip, "docProps/core.xml", "<?xml version=\"1.0\"?><cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>Docx title</dc:title><dc:creator>Docx Author</dc:creator><dc:description>Docx description</dc:description><dc:subject>History</dc:subject><dc:language>en</dc:language><dcterms:created xmlns:dcterms=\"http://purl.org/dc/terms/\">2020-01-01T00:00:00Z</dcterms:created></cp:coreProperties>");
            add(zip, "docProps/thumbnail.jpeg", createPng());
            add(zip, "word/document.xml", "<?xml version=\"1.0\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body><w:p><w:r><w:t>Text</w:t></w:r></w:p></w:body></w:document>");
        }

        DocxParser.DocxData parsed = DocxParser.parseDocx(context, Uri.fromFile(docx));
        assertEquals("Docx title", parsed.book.getTitle());
        assertEquals(1, parsed.book.getAuthors().size());
        assertEquals("Docx Author", parsed.book.getAuthors().get(0).getName());
        assertEquals("Docx description", parsed.book.getDescription());
        assertEquals("History", parsed.book.getGenre());
        assertEquals("en", parsed.book.getLanguage());
        assertEquals(2020, parsed.book.getPublicationYear());
        assertNotNull(parsed.book.getCoverPathOrUri());
        assertTrue(new File(parsed.book.getCoverPathOrUri()).exists());
        new File(parsed.book.getCoverPathOrUri()).delete();
    }

    @Test public void pdfReportsRealPageCountAndStoresFirstPageCover() throws Exception {
        File pdf = cacheFile("metadata-fixture.pdf");
        PdfDocument document = new PdfDocument();
        try (FileOutputStream output = new FileOutputStream(pdf)) {
            try {
                for (int i = 1; i <= 2; i++) {
                    PdfDocument.Page page = document.startPage(new PdfDocument.PageInfo.Builder(300, 400, i).create());
                    Paint paint = new Paint();
                    paint.setColor(Color.BLACK);
                    page.getCanvas().drawText("Page " + i, 40, 60, paint);
                    document.finishPage(page);
                }
                document.writeTo(output);
            } finally {
                document.close();
            }
        }
        PdfMetadataExtractor.PdfData parsed = PdfMetadataExtractor.extract(context, Uri.fromFile(pdf));
        assertEquals(2, parsed.pageCount);
        assertNotNull(parsed.book.getCoverPathOrUri());
        assertTrue(new File(parsed.book.getCoverPathOrUri()).exists());
        new File(parsed.book.getCoverPathOrUri()).delete();
    }

    @Test public void pdfInfoDictionaryProvidesTitleAuthorSubjectAndYear() throws Exception {
        File pdf = cacheFile("metadata-info.pdf");
        writePdfWithInfo(pdf);
        PdfMetadataExtractor.PdfData parsed = PdfMetadataExtractor.extract(context, Uri.fromFile(pdf));
        assertEquals("Info Dictionary Title", parsed.book.getTitle());
        assertEquals("PDF Author", parsed.book.getAuthors().get(0).getName());
        assertEquals("PDF description", parsed.book.getDescription());
        assertEquals(2023, parsed.book.getPublicationYear());
        new File(parsed.book.getCoverPathOrUri()).delete();
    }

    @Test public void roomMigrationAddsPageCountWithoutRemovingExistingFileRows() {
        File databaseFile = new File(context.getCacheDir(), "metadata-migration.db");
        temporaryFiles.add(databaseFile);
        SupportSQLiteOpenHelper.Configuration config = SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(databaseFile.getAbsolutePath())
                .callback(new SupportSQLiteOpenHelper.Callback(2) {
                    @Override public void onCreate(SupportSQLiteDatabase db) {
                        db.execSQL("CREATE TABLE book_files (id INTEGER PRIMARY KEY NOT NULL, file_path_or_uri TEXT, file_type TEXT, file_size INTEGER NOT NULL, file_hash TEXT, date_added INTEGER NOT NULL, is_copied_internal INTEGER NOT NULL DEFAULT 0, last_opened_at INTEGER)");
                    }
                    @Override public void onUpgrade(SupportSQLiteDatabase db, int oldVersion, int newVersion) { }
                }).build();
        SupportSQLiteOpenHelper helper = new FrameworkSQLiteOpenHelperFactory().create(config);
        try {
            SupportSQLiteDatabase db = helper.getWritableDatabase();
            db.execSQL("INSERT INTO book_files(id, file_path_or_uri, file_type, file_size, date_added) VALUES(7, 'kept.epub', 'EPUB', 1234, 99)");
            AppDatabase.MIGRATION_2_3.migrate(db);
            boolean foundPageCount = false;
            try (Cursor columns = db.query("PRAGMA table_info(book_files)")) {
                while (columns.moveToNext()) if ("page_count".equals(columns.getString(columns.getColumnIndexOrThrow("name")))) {
                    foundPageCount = true;
                    assertEquals("0", columns.getString(columns.getColumnIndexOrThrow("dflt_value")));
                }
            }
            assertTrue(foundPageCount);
            try (Cursor row = db.query("SELECT file_path_or_uri, file_size FROM book_files WHERE id = 7")) {
                assertTrue(row.moveToFirst());
                assertEquals("kept.epub", row.getString(0));
                assertEquals(1234, row.getLong(1));
            }
        } finally {
            helper.close();
        }
    }

    private static byte[] createPng() throws Exception {
        Bitmap bitmap = Bitmap.createBitmap(16, 24, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.MAGENTA);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output);
        bitmap.recycle();
        return output.toByteArray();
    }

    private static void add(ZipOutputStream zip, String name, String value) throws Exception {
        add(zip, name, value.getBytes(StandardCharsets.UTF_8));
    }

    private static void add(ZipOutputStream zip, String name, byte[] bytes) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
    }

    private static void addStored(ZipOutputStream zip, String name, byte[] bytes) throws Exception {
        CRC32 crc = new CRC32();
        crc.update(bytes);
        ZipEntry entry = new ZipEntry(name);
        entry.setMethod(ZipEntry.STORED);
        entry.setSize(bytes.length);
        entry.setCompressedSize(bytes.length);
        entry.setCrc(crc.getValue());
        zip.putNextEntry(entry);
        zip.write(bytes);
        zip.closeEntry();
    }

    private static void writePdfWithInfo(File outputFile) throws Exception {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
        String[] objects = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 400] /Resources << >> /Contents 4 0 R >>",
                "<< /Length 0 >>\nstream\n\nendstream",
                "<< /Title (Info Dictionary Title) /Author (PDF Author) /Subject (PDF description) /CreationDate (D:20230401000000Z) >>"
        };
        long[] offsets = new long[objects.length + 1];
        for (int i = 0; i < objects.length; i++) {
            offsets[i + 1] = pdf.size();
            pdf.write(((i + 1) + " 0 obj\n" + objects[i] + "\nendobj\n").getBytes(StandardCharsets.US_ASCII));
        }
        long xrefOffset = pdf.size();
        pdf.write(("xref\n0 " + (objects.length + 1) + "\n0000000000 65535 f \n").getBytes(StandardCharsets.US_ASCII));
        for (int i = 1; i < offsets.length; i++) pdf.write(String.format(java.util.Locale.US, "%010d 00000 n \n", offsets[i]).getBytes(StandardCharsets.US_ASCII));
        pdf.write(("trailer\n<< /Size " + (objects.length + 1) + " /Root 1 0 R /Info 5 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n").getBytes(StandardCharsets.US_ASCII));
        try (FileOutputStream file = new FileOutputStream(outputFile)) { pdf.writeTo(file); }
    }
}
