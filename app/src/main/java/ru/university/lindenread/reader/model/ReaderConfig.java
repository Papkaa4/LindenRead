package ru.university.lindenread.reader.model;

public class ReaderConfig {
    private ReaderTheme theme;
    private int fontSizeSp;
    private String fontFamily;
    private float lineHeightRatio;
    private int marginPaddingDp;
    private ReadingMode readingMode;
    private TextAlignment textAlignment;

    public ReaderConfig() {
        this.theme = ReaderTheme.LIGHT;
        this.fontSizeSp = 18;
        this.fontFamily = "sans-serif";
        this.lineHeightRatio = 1.4f;
        this.marginPaddingDp = 16;
        this.readingMode = ReadingMode.SCROLL;
        this.textAlignment = TextAlignment.JUSTIFY;
    }

    public ReaderTheme getTheme() { return theme; }
    public void setTheme(ReaderTheme theme) { this.theme = theme; }

    public int getFontSizeSp() { return fontSizeSp; }
    public void setFontSizeSp(int fontSizeSp) { this.fontSizeSp = fontSizeSp; }

    public String getFontFamily() { return fontFamily; }
    public void setFontFamily(String fontFamily) { this.fontFamily = fontFamily; }

    public float getLineHeightRatio() { return lineHeightRatio; }
    public void setLineHeightRatio(float lineHeightRatio) { this.lineHeightRatio = lineHeightRatio; }

    public int getMarginPaddingDp() { return marginPaddingDp; }
    public void setMarginPaddingDp(int marginPaddingDp) { this.marginPaddingDp = marginPaddingDp; }

    public ReadingMode getReadingMode() { return readingMode; }
    public void setReadingMode(ReadingMode readingMode) { this.readingMode = readingMode == null ? ReadingMode.SCROLL : readingMode; }

    public TextAlignment getTextAlignment() { return textAlignment; }
    public void setTextAlignment(TextAlignment textAlignment) { this.textAlignment = textAlignment == null ? TextAlignment.JUSTIFY : textAlignment; }
}
