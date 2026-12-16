package ru.university.lindenread.reader.model;

public class ReaderPosition {
    private int pageIndex;
    private String locator;
    private float percent;

    public ReaderPosition() {}

    public ReaderPosition(int pageIndex, String locator, float percent) {
        this.pageIndex = pageIndex;
        this.locator = locator;
        this.percent = percent;
    }

    public int getPageIndex() { return pageIndex; }
    public void setPageIndex(int pageIndex) { this.pageIndex = pageIndex; }

    public String getLocator() { return locator; }
    public void setLocator(String locator) { this.locator = locator; }

    public float getPercent() { return percent; }
    public void setPercent(float percent) { this.percent = percent; }
}
