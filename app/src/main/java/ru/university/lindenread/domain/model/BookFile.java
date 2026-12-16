package ru.university.lindenread.domain.model;

public class BookFile {
    private long id;
    private long bookId;
    private String filePathOrUri;
    private BookFileType fileType;
    private long fileSize;
    private String fileHash;
    private long dateAdded;
    private boolean isCopiedInternal;
    private Long lastOpenedAt;
    private int pageCount;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getBookId() { return bookId; }
    public void setBookId(long bookId) { this.bookId = bookId; }

    public String getFilePathOrUri() { return filePathOrUri; }
    public void setFilePathOrUri(String filePathOrUri) { this.filePathOrUri = filePathOrUri; }

    public BookFileType getFileType() { return fileType; }
    public void setFileType(BookFileType fileType) { this.fileType = fileType; }

    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }

    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }

    public long getDateAdded() { return dateAdded; }
    public void setDateAdded(long dateAdded) { this.dateAdded = dateAdded; }

    public boolean isCopiedInternal() { return isCopiedInternal; }
    public void setCopiedInternal(boolean copiedInternal) { isCopiedInternal = copiedInternal; }

    public Long getLastOpenedAt() { return lastOpenedAt; }
    public void setLastOpenedAt(Long lastOpenedAt) { this.lastOpenedAt = lastOpenedAt; }
    public int getPageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }
}
