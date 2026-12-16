package ru.university.lindenread.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.List;

import ru.university.lindenread.common.AppExecutors;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.dao.BookDao;
import ru.university.lindenread.data.db.entity.AuthorEntity;
import ru.university.lindenread.data.db.entity.BookAuthorCrossRef;
import ru.university.lindenread.data.db.entity.BookCollectionCrossRef;
import ru.university.lindenread.data.db.entity.BookEntity;
import ru.university.lindenread.data.db.entity.BookFileEntity;
import ru.university.lindenread.data.db.entity.BookSeriesCrossRef;
import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.data.db.relation.BookWithDetails;
import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.domain.model.ReadingStatus;
import ru.university.lindenread.domain.repository.BookRepository;

public class BookRepositoryImpl implements BookRepository {

    private final BookDao bookDao;
    private final AppExecutors executors;

    public BookRepositoryImpl(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.bookDao = db.bookDao();
        this.executors = AppExecutors.getInstance();
    }

    @Override
    public LiveData<List<Book>> getAllActiveBooks() {
        return androidx.lifecycle.Transformations.map(bookDao.getAllActiveBooksWithDetails(), input -> {
            List<Book> result = new ArrayList<>();
            if (input != null) {
                for (BookWithDetails bwd : input) {
                    result.add(mapToDomain(bwd));
                }
            }
            return result;
        });
    }

    @Override
    public LiveData<List<Book>> getBooksByStatus(ReadingStatus status) {
        return androidx.lifecycle.Transformations.map(bookDao.getBooksByStatus(status.name()), input -> {
            List<Book> result = new ArrayList<>();
            if (input != null) {
                for (BookWithDetails bwd : input) {
                    result.add(mapToDomain(bwd));
                }
            }
            return result;
        });
    }

    @Override
    public LiveData<List<Book>> getFavoriteBooks() {
        return androidx.lifecycle.Transformations.map(bookDao.getFavoriteBooks(), input -> {
            List<Book> result = new ArrayList<>();
            if (input != null) {
                for (BookWithDetails bwd : input) {
                    result.add(mapToDomain(bwd));
                }
            }
            return result;
        });
    }

    @Override
    public LiveData<List<Book>> getDeletedBooks() {
        return androidx.lifecycle.Transformations.map(bookDao.getDeletedBooks(), input -> {
            List<Book> result = new ArrayList<>();
            if (input != null) {
                for (BookWithDetails bwd : input) {
                    result.add(mapToDomain(bwd));
                }
            }
            return result;
        });
    }

    @Override
    public LiveData<Book> getBookById(long bookId) {
        return androidx.lifecycle.Transformations.map(bookDao.getBookWithDetailsById(bookId), input -> input != null ? mapToDomain(input) : null);
    }

    @Override public LiveData<List<Book>> getBooksInCollection(long collectionId) {
        return androidx.lifecycle.Transformations.map(bookDao.getBooksForCollection(collectionId), rows -> {
            List<Book> result = new ArrayList<>();
            if (rows != null) for (BookWithDetails row : rows) result.add(mapToDomain(row));
            return result;
        });
    }

    @Override
    public void insertBookWithFile(final Book book, final String filePathOrUri, final String fileType, final long fileSize, final String fileHash, final boolean isCopiedInternal, final Runnable onComplete) {
        executors.diskIO().execute(() -> {
            long now = System.currentTimeMillis();
            BookEntity entity = new BookEntity();
            entity.title = book.getTitle() != null ? book.getTitle() : "Без названия";
            entity.subtitle = book.getSubtitle();
            entity.description = book.getDescription();
            entity.genre = book.getGenre();
            entity.language = book.getLanguage();
            entity.publisher = book.getPublisher();
            entity.publicationYear = book.getPublicationYear();
            entity.createdAt = now;
            entity.updatedAt = now;
            entity.isFavorite = book.isFavorite();
            entity.isDeleted = false;
            entity.status = book.getStatus() != null ? book.getStatus().name() : ReadingStatus.UNREAD.name();
            entity.coverPathOrUri = book.getCoverPathOrUri();

            long bookId = bookDao.insertBook(entity);

            BookFileEntity fileEntity = new BookFileEntity();
            fileEntity.bookId = bookId;
            fileEntity.filePathOrUri = filePathOrUri;
            fileEntity.fileType = fileType;
            fileEntity.fileSize = fileSize;
            fileEntity.fileHash = fileHash;
            fileEntity.dateAdded = now;
            fileEntity.isCopiedInternal = isCopiedInternal;
            bookDao.insertFile(fileEntity);

            if (book.getAuthors() != null) {
                for (Author author : book.getAuthors()) {
                    bookDao.insertBookAuthorCrossRef(new BookAuthorCrossRef(bookId, author.getId()));
                }
            }

            if (onComplete != null) {
                executors.mainThread().execute(onComplete);
            }
        });
    }

    @Override
    public void updateBookStatus(final long bookId, final ReadingStatus status) {
        updateBookStatus(bookId, status, null);
    }

    @Override public void updateBookStatus(final long bookId, final ReadingStatus status, final ActionCallback callback) {
        executors.diskIO().execute(() -> {
            boolean success = false;
            try { BookEntity entity = bookDao.getBookByIdSync(bookId); if (entity != null) { entity.status = status.name(); entity.updatedAt = System.currentTimeMillis(); bookDao.updateBook(entity); success = true; } }
            catch (Exception ignored) { }
            notifyResult(callback, success);
        });
    }

    @Override
    public void toggleFavorite(final long bookId) {
        toggleFavorite(bookId, null);
    }

    @Override public void toggleFavorite(final long bookId, final ActionCallback callback) {
        executors.diskIO().execute(() -> {
            boolean success = false;
            try { BookEntity entity = bookDao.getBookByIdSync(bookId); if (entity != null) { entity.isFavorite = !entity.isFavorite; entity.updatedAt = System.currentTimeMillis(); bookDao.updateBook(entity); success = true; } }
            catch (Exception ignored) { }
            notifyResult(callback, success);
        });
    }

    @Override
    public void moveToTrash(final long bookId) {
        moveToTrash(bookId, null);
    }

    @Override public void moveToTrash(final long bookId, final ActionCallback callback) {
        executors.diskIO().execute(() -> { boolean success = false; try { bookDao.moveToTrash(bookId, System.currentTimeMillis()); success = true; } catch (Exception ignored) { } notifyResult(callback, success); });
    }

    @Override public void addBookToCollection(long bookId, long collectionId, ActionCallback callback) {
        executors.diskIO().execute(() -> { boolean success = false; try { BookCollectionCrossRef ref = new BookCollectionCrossRef(); ref.bookId = bookId; ref.collectionId = collectionId; ref.addedAt = System.currentTimeMillis(); bookDao.insertBookCollectionCrossRef(ref); success = true; } catch (Exception ignored) { } notifyResult(callback, success); });
    }

    @Override public void removeBookFromCollection(long bookId, long collectionId, ActionCallback callback) {
        executors.diskIO().execute(() -> { boolean success = false; try { bookDao.removeBookFromCollection(bookId, collectionId); success = true; } catch (Exception ignored) { } notifyResult(callback, success); });
    }

    private void notifyResult(ActionCallback callback, boolean success) { if (callback != null) executors.mainThread().execute(() -> callback.onResult(success)); }

    @Override
    public void restoreFromTrash(final long bookId) {
        executors.diskIO().execute(() -> bookDao.restoreFromTrash(bookId));
    }

    @Override public void restoreFromTrash(final long bookId, final ActionCallback callback) {
        executors.diskIO().execute(() -> { boolean success = false; try { bookDao.restoreFromTrash(bookId); success = true; } catch (Exception ignored) { } notifyResult(callback, success); });
    }

    @Override
    public void deleteBookPermanently(final long bookId) {
        executors.diskIO().execute(() -> bookDao.deleteBookPermanently(bookId));
    }

    @Override public void deleteBookPermanently(final long bookId, final ActionCallback callback) {
        executors.diskIO().execute(() -> { boolean success = false; try { bookDao.deleteBookPermanently(bookId); success = true; } catch (Exception ignored) { } notifyResult(callback, success); });
    }

    @Override
    public void emptyTrash() {
        executors.diskIO().execute(bookDao::emptyTrash);
    }

    private Book mapToDomain(BookWithDetails bwd) {
        Book b = new Book();
        b.setId(bwd.book.id);
        b.setTitle(bwd.book.title);
        b.setSubtitle(bwd.book.subtitle);
        b.setDescription(bwd.book.description);
        b.setGenre(bwd.book.genre);
        b.setLanguage(bwd.book.language);
        b.setPublisher(bwd.book.publisher);
        b.setPublicationYear(bwd.book.publicationYear);
        b.setCreatedAt(bwd.book.createdAt);
        b.setUpdatedAt(bwd.book.updatedAt);
        b.setFavorite(bwd.book.isFavorite);
        b.setDeleted(bwd.book.isDeleted);
        b.setDeletedAt(bwd.book.deletedAt);
        try {
            b.setStatus(ReadingStatus.valueOf(bwd.book.status));
        } catch (Exception e) {
            b.setStatus(ReadingStatus.UNREAD);
        }
        b.setCoverPathOrUri(bwd.book.coverPathOrUri);
        if (bwd.series != null && !bwd.series.isEmpty()) {
            b.setSeriesName(bwd.series.get(0).name);
            if (bwd.seriesRefs != null) for (BookSeriesCrossRef ref : bwd.seriesRefs) {
                if (ref.seriesId == bwd.series.get(0).id) { b.setSeriesNumber(ref.numberInSeries); break; }
            }
        }

        if (bwd.authors != null) {
            List<Author> authors = new ArrayList<>();
            for (AuthorEntity ae : bwd.authors) {
                Author a = new Author();
                a.setId(ae.id);
                a.setName(ae.name);
                a.setSortName(ae.sortName);
                a.setBiography(ae.biography);
                authors.add(a);
            }
            b.setAuthors(authors);
        }

        if (bwd.files != null) {
            List<BookFile> files = new ArrayList<>();
            for (BookFileEntity fe : bwd.files) {
                BookFile bf = new BookFile();
                bf.setId(fe.id);
                bf.setBookId(fe.bookId);
                bf.setFilePathOrUri(fe.filePathOrUri);
                BookFileType storedType = null;
                try {
                    storedType = fe.fileType != null ? BookFileType.valueOf(fe.fileType) : null;
                } catch (IllegalArgumentException ignored) { }
                bf.setFileType(storedType != null && storedType != BookFileType.UNKNOWN
                        ? storedType : BookFileType.fromExtension(fe.filePathOrUri));
                bf.setFileSize(fe.fileSize);
                bf.setFileHash(fe.fileHash);
                bf.setDateAdded(fe.dateAdded);
                bf.setCopiedInternal(fe.isCopiedInternal);
                bf.setLastOpenedAt(fe.lastOpenedAt);
                bf.setPageCount(fe.pageCount);
                files.add(bf);
            }
            b.setFiles(files);
        }
        return b;
    }
}
