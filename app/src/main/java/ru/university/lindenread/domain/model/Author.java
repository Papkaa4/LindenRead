package ru.university.lindenread.domain.model;

public class Author {
    private long id;
    private String name;
    private String sortName;
    private String biography;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSortName() { return sortName; }
    public void setSortName(String sortName) { this.sortName = sortName; }

    public String getBiography() { return biography; }
    public void setBiography(String biography) { this.biography = biography; }
}
