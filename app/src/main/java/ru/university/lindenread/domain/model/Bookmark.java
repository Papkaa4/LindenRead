package ru.university.lindenread.domain.model;

public class Bookmark {
    private long id;
    private long fileId;
    private String title;
    private String positionLocator;
    private int pageOrOffset;
    private long createdAt;
    private String previewText;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getFileId() { return fileId; }
    public void setFileId(long fileId) { this.fileId = fileId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPositionLocator() { return positionLocator; }
    public void setPositionLocator(String positionLocator) { this.positionLocator = positionLocator; }

    public int getPageOrOffset() { return pageOrOffset; }
    public void setPageOrOffset(int pageOrOffset) { this.pageOrOffset = pageOrOffset; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public String getPreviewText() { return previewText; }
    public void setPreviewText(String previewText) { this.previewText = previewText; }
}
