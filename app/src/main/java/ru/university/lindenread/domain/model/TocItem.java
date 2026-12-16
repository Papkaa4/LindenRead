package ru.university.lindenread.domain.model;

public class TocItem {
    private String title;
    private String href;
    private int pageIndex;
    private int level;

    public TocItem(String title, String href, int pageIndex, int level) {
        this.title = title;
        this.href = href;
        this.pageIndex = pageIndex;
        this.level = level;
    }

    public String getTitle() { return title; }
    public String getHref() { return href; }
    public int getPageIndex() { return pageIndex; }
    public int getLevel() { return level; }
}
