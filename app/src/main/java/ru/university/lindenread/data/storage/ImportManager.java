package ru.university.lindenread.data.storage;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Log;

import java.io.File;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import ru.university.lindenread.common.AppExecutors;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.dao.AuthorDao;
import ru.university.lindenread.data.db.dao.BookDao;
import ru.university.lindenread.data.db.dao.SeriesDao;
import ru.university.lindenread.data.db.entity.AuthorEntity;
import ru.university.lindenread.data.db.entity.BookAuthorCrossRef;
import ru.university.lindenread.data.db.entity.BookEntity;
import ru.university.lindenread.data.db.entity.BookFileEntity;
import ru.university.lindenread.data.db.entity.BookSeriesCrossRef;
import ru.university.lindenread.data.db.entity.SeriesEntity;
import ru.university.lindenread.data.db.relation.BookWithDetails;
import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.domain.model.ReadingStatus;
import ru.university.lindenread.reader.parser.DocxParser;
import ru.university.lindenread.reader.parser.EpubParser;
import ru.university.lindenread.reader.parser.Fb2Parser;
import ru.university.lindenread.reader.parser.MobiParser;
import ru.university.lindenread.reader.parser.PdfMetadataExtractor;

public class ImportManager {

    private static final String TAG = "LindenRead_Import";

    public interface ImportCallback {
        void onSuccess(long bookId, String title);
        void onDuplicateFound(long existingBookId, String title);
        void onError(Throwable throwable);
    }

    public static void importUri(final Context context, final Uri uri, final boolean copyLocally, final ImportCallback callback) {
        Log.d(TAG, "Starting import for URI: " + uri);
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                // 1. Accessibility check
                boolean accessible = StorageAccessManager.isFileAccessible(context, uri.toString());
                if (!accessible) {
                    throw new IllegalStateException("Файл недоступен для чтения");
                }

                // 2. Hash computation
                String hash = FileHasher.calculateSha256(context, uri);

                BookDao bookDao = AppDatabase.getInstance(context).bookDao();
                AuthorDao authorDao = AppDatabase.getInstance(context).authorDao();
                SeriesDao seriesDao = AppDatabase.getInstance(context).seriesDao();

                // Keep the matching row and refresh its metadata after parsing; never delete reading progress.
                BookFileEntity duplicateFile = hash == null ? null : bookDao.getFileByHash(hash);

                // 4. File name and Real File Size determination
                String fileName = getDisplayName(context, uri);
                long fileSize = getFileSize(context, uri);

                BookFileType fileType = BookFileType.resolveFileType(context, uri, fileName);
                if (fileType == BookFileType.UNKNOWN) {
                    throw new IllegalArgumentException("Формат файла \"" + fileName + "\" не поддерживается");
                }

                Log.d(TAG, "Resolved file type: " + fileType + " for file: " + fileName + " (" + fileSize + " bytes)");

                String title = stripExtension(fileName);
                java.util.List<String> authorNames = new java.util.ArrayList<>();
                String description = null;
                String coverPath = null;
                String genre = null;
                String seriesName = null;
                int seriesNumber = 0;
                String language = null;
                String publisher = null;
                int publicationYear = 0;
                int pdfPageCount = 0;

                // 5. Format Parsing
                try {
                    switch (fileType) {
                        case EPUB:
                            EpubParser.EpubData epubData = EpubParser.parseEpub(context, uri);
                            if (epubData.book.getTitle() != null && !epubData.book.getTitle().trim().isEmpty()) {
                                title = epubData.book.getTitle().trim();
                            }
                            for (Author author : epubData.book.getAuthors()) if (author.getName() != null && !author.getName().trim().isEmpty()) authorNames.add(author.getName().trim());
                            description = epubData.book.getDescription();
                            coverPath = epubData.book.getCoverPathOrUri();
                            genre = epubData.book.getGenre();
                            seriesName = epubData.book.getSeriesName();
                            seriesNumber = epubData.book.getSeriesNumber();
                            language = epubData.book.getLanguage();
                            publisher = epubData.book.getPublisher();
                            publicationYear = epubData.book.getPublicationYear();
                            break;

                        case FB2:
                            Fb2Parser.Fb2Data fb2Data = Fb2Parser.parseFb2(context, uri);
                            if (fb2Data.book.getTitle() != null && !fb2Data.book.getTitle().trim().isEmpty()) {
                                title = fb2Data.book.getTitle().trim();
                            }
                            for (Author author : fb2Data.book.getAuthors()) if (author.getName() != null && !author.getName().trim().isEmpty()) authorNames.add(author.getName().trim());
                            description = fb2Data.book.getDescription();
                            coverPath = fb2Data.book.getCoverPathOrUri();
                            genre = fb2Data.book.getGenre();
                            seriesName = fb2Data.seriesName;
                            seriesNumber = fb2Data.seriesNumber;
                            language = fb2Data.book.getLanguage();
                            publisher = fb2Data.book.getPublisher();
                            publicationYear = fb2Data.book.getPublicationYear();
                            break;

                        case DOCX:
                            DocxParser.DocxData docxData = DocxParser.parseDocx(context, uri);
                            if (hasText(docxData.book.getTitle())) title = docxData.book.getTitle().trim();
                            for (Author author : docxData.book.getAuthors()) if (hasText(author.getName())) authorNames.add(author.getName().trim());
                            description = docxData.book.getDescription();
                            coverPath = docxData.book.getCoverPathOrUri();
                            genre = docxData.book.getGenre();
                            language = docxData.book.getLanguage();
                            publisher = docxData.book.getPublisher();
                            publicationYear = docxData.book.getPublicationYear();
                            break;

                        case PDF:
                            PdfMetadataExtractor.PdfData pdfData = PdfMetadataExtractor.extract(context, uri);
                            if (hasText(pdfData.book.getTitle())) title = pdfData.book.getTitle().trim();
                            for (Author author : pdfData.book.getAuthors()) if (hasText(author.getName())) authorNames.add(author.getName().trim());
                            description = pdfData.book.getDescription();
                            coverPath = pdfData.book.getCoverPathOrUri();
                            pdfPageCount = pdfData.pageCount;
                            break;

                        case MOBI:
                            MobiParser.MobiData mobiData = MobiParser.parseMobi(context, uri);
                            if (mobiData.book.getTitle() != null && !mobiData.book.getTitle().trim().isEmpty()) {
                                title = mobiData.book.getTitle().trim();
                            }
                            authorNames.clear();
                            for (Author author : mobiData.book.getAuthors()) if (author.getName() != null && !author.getName().trim().isEmpty()) authorNames.add(author.getName().trim());
                            description = mobiData.book.getDescription();
                            coverPath = mobiData.book.getCoverPathOrUri();
                            genre = mobiData.book.getGenre();
                            language = mobiData.book.getLanguage();
                            publisher = mobiData.book.getPublisher();
                            publicationYear = mobiData.book.getPublicationYear();
                            seriesName = mobiData.book.getSeriesName();
                            seriesNumber = mobiData.book.getSeriesNumber();
                            break;

                        default:
                            if (fileType == BookFileType.TXT) title = stripExtension(fileName);
                            break;
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Metadata extraction warning: " + e.getMessage());
                    if (fileType == BookFileType.FB2 || fileType == BookFileType.MOBI) throw e;
                }

                // 6. Path and storage handling
                String finalPath = uri.toString();
                boolean isCopiedInternal = false;

                if (copyLocally) {
                    File copiedFile = LocalFileStore.copyFileToInternalStorage(context, uri, fileName);
                    if (copiedFile != null) {
                        finalPath = copiedFile.getAbsolutePath();
                        isCopiedInternal = true;
                    }
                } else {
                    StorageAccessManager.takePersistableUriPermission(context, uri, null);
                }

                // 7. Insert or refresh metadata without replacing the user's status/progress.
                long now = System.currentTimeMillis();
                final boolean wasDuplicate = duplicateFile != null;
                final String importedTitle = title;
                final String importedDescription = description;
                final String importedGenre = genre;
                final String importedLanguage = language;
                final String importedPublisher = publisher;
                final int importedYear = publicationYear;
                final String importedCover = coverPath;
                final String importedSeries = seriesName;
                final int importedSeriesNumber = seriesNumber;
                final String importedPath = finalPath;
                final boolean copiedInternally = isCopiedInternal;
                final int importedPageCount = pdfPageCount;
                final java.util.List<String> importedAuthors = new java.util.ArrayList<>(authorNames);
                final BookFileEntity existingFile = duplicateFile;
                final long importedSize = fileSize;
                final String importedHash = hash;
                final BookFileType importedType = fileType;
                long bookId = AppDatabase.getInstance(context).runInTransaction(() -> {
                    long targetBookId;
                    if (existingFile != null) targetBookId = existingFile.bookId;
                    else {
                        targetBookId = findMatchingWork(bookDao, importedTitle, importedAuthors);
                        if (targetBookId < 0) {
                            BookEntity created = new BookEntity();
                            created.title = hasText(importedTitle) ? importedTitle.trim() : "Без названия";
                            created.createdAt = now;
                            created.updatedAt = now;
                            created.status = ReadingStatus.UNREAD.name();
                            targetBookId = bookDao.insertBook(created);
                        }
                    }

                    BookEntity bookEntity = bookDao.getBookByIdSync(targetBookId);
                    if (bookEntity == null) throw new IllegalStateException("Не удалось обновить метаданные книги");
                    if (hasText(importedTitle)) bookEntity.title = importedTitle.trim();
                    if (hasText(importedDescription)) bookEntity.description = importedDescription.trim();
                    if (hasText(importedGenre)) bookEntity.genre = importedGenre.trim();
                    if (hasText(importedLanguage)) bookEntity.language = importedLanguage.trim();
                    if (hasText(importedPublisher)) bookEntity.publisher = importedPublisher.trim();
                    if (importedYear > 0) bookEntity.publicationYear = importedYear;
                    if (hasText(importedCover)) bookEntity.coverPathOrUri = importedCover;
                    bookEntity.updatedAt = now;
                    bookDao.updateBook(bookEntity);

                    if (existingFile != null) {
                        existingFile.filePathOrUri = importedPath;
                        existingFile.fileType = importedType.name();
                        if (importedSize > 0) existingFile.fileSize = importedSize;
                        if (importedHash != null) existingFile.fileHash = importedHash;
                        if (importedPageCount > 0) existingFile.pageCount = importedPageCount;
                        bookDao.updateFile(existingFile);
                    } else {
                        BookFileEntity newFile = new BookFileEntity();
                        newFile.bookId = targetBookId;
                        newFile.filePathOrUri = importedPath;
                        newFile.fileType = importedType.name();
                        newFile.fileSize = importedSize;
                        newFile.fileHash = importedHash;
                        newFile.dateAdded = now;
                        newFile.isCopiedInternal = copiedInternally;
                        newFile.pageCount = importedPageCount;
                        bookDao.insertFile(newFile);
                    }

                    for (String authorName : importedAuthors) {
                        if (!hasText(authorName)) continue;
                        String normalizedAuthor = authorName.trim();
                        AuthorEntity existingAuthor = authorDao.getAuthorByName(normalizedAuthor);
                        long authorId;
                        if (existingAuthor != null) authorId = existingAuthor.id;
                        else {
                            AuthorEntity newAuthor = new AuthorEntity();
                            newAuthor.name = normalizedAuthor;
                            authorId = authorDao.insertAuthor(newAuthor);
                        }
                        bookDao.insertBookAuthorCrossRef(new BookAuthorCrossRef(targetBookId, authorId));
                    }

                    if (hasText(importedSeries)) {
                        String normalizedSeries = importedSeries.trim();
                        SeriesEntity existingSeries = seriesDao.getSeriesByName(normalizedSeries);
                        long seriesId;
                        if (existingSeries != null) seriesId = existingSeries.id;
                        else {
                            SeriesEntity newSeries = new SeriesEntity();
                            newSeries.name = normalizedSeries;
                            seriesId = seriesDao.insertSeries(newSeries);
                            if (seriesId < 0) {
                                existingSeries = seriesDao.getSeriesByName(normalizedSeries);
                                if (existingSeries == null) throw new IllegalStateException("Не удалось сохранить серию книги");
                                seriesId = existingSeries.id;
                            }
                        }
                        bookDao.clearSeriesForBook(targetBookId);
                        BookSeriesCrossRef seriesRef = new BookSeriesCrossRef();
                        seriesRef.bookId = targetBookId;
                        seriesRef.seriesId = seriesId;
                        seriesRef.numberInSeries = importedSeriesNumber;
                        bookDao.insertBookSeriesCrossRef(seriesRef);
                    }
                    return targetBookId;
                });

                final String finalTitle = title;
                if (callback != null) {
                    final long resultBookId = bookId;
                    if (wasDuplicate) AppExecutors.getInstance().mainThread().execute(() -> callback.onDuplicateFound(resultBookId, finalTitle));
                    else AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess(resultBookId, finalTitle));
                }
            } catch (Exception e) {
                Log.e(TAG, "Import failed: " + e.getMessage(), e);
                if (callback != null) {
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onError(e));
                }
            }
        });
    }

    private static String getDisplayName(Context context, Uri uri) {
        if (context == null || uri == null) return "Книга";
        try (Cursor cursor = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex != -1) {
                    String name = cursor.getString(nameIndex);
                    if (name != null && !name.isEmpty()) return name;
                }
            }
        } catch (Exception ignored) {}
        String lastSegment = uri.getLastPathSegment();
        return lastSegment != null ? lastSegment : "Книга";
    }

    private static long getFileSize(Context context, Uri uri) {
        if (context == null || uri == null) return 0L;
        try (Cursor cursor = context.getContentResolver().query(uri, new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex != -1) {
                    long size = cursor.getLong(sizeIndex);
                    if (size >= 0) return size;
                }
            }
        } catch (Exception ignored) {}
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            try { return new File(uri.getPath()).length(); } catch (Exception ignored) { }
        }
        return 0L;
    }

    private static boolean hasText(String value) { return value != null && !value.trim().isEmpty(); }

    private static String stripExtension(String name) {
        if (name == null) return "Без названия";
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        int dot = name.lastIndexOf('.');
        return (dot > slash ? name.substring(0, dot) : name).trim();
    }

    /** Groups additional formats only when normalized title and a non-empty full author set match. */
    private static long findMatchingWork(BookDao dao, String title, java.util.List<String> authorNames) {
        if (!hasText(title) || authorNames == null || authorNames.isEmpty()) return -1L;
        Set<String> requested = new HashSet<>();
        for (String name : authorNames) if (hasText(name)) requested.add(name.trim().toLowerCase(Locale.ROOT));
        if (requested.isEmpty()) return -1L;
        try {
            for (BookWithDetails candidate : dao.findActiveBooksByTitle(title.trim())) {
                Set<String> existing = new HashSet<>();
                if (candidate.authors != null) for (AuthorEntity author : candidate.authors)
                    if (hasText(author.name)) existing.add(author.name.trim().toLowerCase(Locale.ROOT));
                if (!existing.isEmpty() && existing.equals(requested)) return candidate.book.id;
            }
        } catch (Exception error) {
            Log.w(TAG, "Could not match another format to an existing work: " + error.getMessage());
        }
        return -1L;
    }
}
