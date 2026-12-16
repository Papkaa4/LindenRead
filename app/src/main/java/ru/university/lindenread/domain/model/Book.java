package ru.university.lindenread.domain.model;

import java.util.ArrayList;
import java.util.List;

public class Book {
    private long id;
    private String title;
    private String subtitle;
    private String description;
    private String genre;
    private String language;
    private String publisher;
    private int publicationYear;
    private long createdAt;
    private long updatedAt;
    private boolean isFavorite;
    private boolean isDeleted;
    private Long deletedAt;
    private ReadingStatus status;
    private String coverPathOrUri;
    private String seriesName;
    private int seriesNumber;

    private List<Author> authors = new ArrayList<>();
    private List<BookFile> files = new ArrayList<>();

    public Book() {
        this.status = ReadingStatus.UNREAD;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }

    public String getSeriesName() { return seriesName; }
    public void setSeriesName(String seriesName) { this.seriesName = seriesName; }
    public int getSeriesNumber() { return seriesNumber; }
    public void setSeriesNumber(int seriesNumber) { this.seriesNumber = seriesNumber; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }

    public int getPublicationYear() { return publicationYear; }
    public void setPublicationYear(int publicationYear) { this.publicationYear = publicationYear; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }

    public boolean isDeleted() { return isDeleted; }
    public void setDeleted(boolean deleted) { isDeleted = deleted; }

    public Long getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Long deletedAt) { this.deletedAt = deletedAt; }

    public ReadingStatus getStatus() { return status; }
    public void setStatus(ReadingStatus status) { this.status = status; }

    public String getCoverPathOrUri() { return coverPathOrUri; }
    public void setCoverPathOrUri(String coverPathOrUri) { this.coverPathOrUri = coverPathOrUri; }

    public List<Author> getAuthors() { return authors; }
    public void setAuthors(List<Author> authors) { this.authors = authors; }

    public List<BookFile> getFiles() { return files; }
    public void setFiles(List<BookFile> files) { this.files = files; }
}
