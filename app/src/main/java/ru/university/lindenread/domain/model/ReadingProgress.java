package ru.university.lindenread.domain.model;

public class ReadingProgress {
    private long id;
    private long fileId;
    private int lastPositionIndex;
    private String lastPositionLocator;
    private float percentCompleted;
    private int totalPagesOrChars;
    private String currentChapterTitle;
    private long updatedAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getFileId() { return fileId; }
    public void setFileId(long fileId) { this.fileId = fileId; }

    public int getLastPositionIndex() { return lastPositionIndex; }
    public void setLastPositionIndex(int lastPositionIndex) { this.lastPositionIndex = lastPositionIndex; }

    public String getLastPositionLocator() { return lastPositionLocator; }
    public void setLastPositionLocator(String lastPositionLocator) { this.lastPositionLocator = lastPositionLocator; }

    public float getPercentCompleted() { return percentCompleted; }
    public void setPercentCompleted(float percentCompleted) { this.percentCompleted = percentCompleted; }

    public int getTotalPagesOrChars() { return totalPagesOrChars; }
    public void setTotalPagesOrChars(int totalPagesOrChars) { this.totalPagesOrChars = totalPagesOrChars; }

    public String getCurrentChapterTitle() { return currentChapterTitle; }
    public void setCurrentChapterTitle(String currentChapterTitle) { this.currentChapterTitle = currentChapterTitle; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
