package ru.university.lindenread.reader.engine;

import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;
import ru.university.lindenread.reader.model.ReaderTheme;
import ru.university.lindenread.reader.model.ReadingMode;
import ru.university.lindenread.reader.model.TextAlignment;

/** Shared document layout, mode switching, pagination metrics and WebView position tracking. */
public final class ReaderWebViewController {
    private final WebView webView;
    private List<String> sections = new ArrayList<>();
    private List<String> baseUrls = new ArrayList<>();
    private ReaderConfig config = new ReaderConfig();
    private Consumer<ReaderPosition> positionListener;
    private Runnable readyListener;
    private ReaderPosition pendingPosition;
    private ReaderPosition lastKnownPosition;
    private boolean loaded;
    private boolean closed;
    private long renderGeneration;
    private String activeRenderUrl;
    private ReaderPosition pendingReport;
    private final Runnable reportRunnable = () -> {
        if (positionListener != null && pendingReport != null) positionListener.accept(pendingReport);
        pendingReport = null;
    };

    public ReaderWebViewController(WebView webView) {
        this.webView = webView;
        if (webView instanceof ReaderWebView) ((ReaderWebView) webView).setScrollListener(this::dispatchPosition);
        if (webView != null) webView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l == or - ol && b - t == ob - ot) return;
            ReaderPosition previous = lastKnownPosition;
            if (!loaded || closed || previous == null) return;
            float preservePercent = previous.getPercent();
            webView.post(() -> {
                if (!closed && loaded) seekToPercent(preservePercent);
                dispatchPosition();
            });
        });
    }

    public void setPositionListener(Consumer<ReaderPosition> listener) { positionListener = listener; }
    public void setReadyListener(Runnable listener) { readyListener = listener; }
    public boolean isPageMode() { return config.getReadingMode() == ReadingMode.PAGED; }

    public void setDocument(List<String> content, List<String> urls, ReaderConfig readerConfig) {
        closed = false;
        sections = content == null ? new ArrayList<>() : new ArrayList<>(content);
        baseUrls = urls == null ? new ArrayList<>() : new ArrayList<>(urls);
        config = readerConfig == null ? new ReaderConfig() : readerConfig;
        loaded = false;
        render(0f);
    }

    public void applyConfig(ReaderConfig readerConfig) {
        float percent = getCurrentPosition().getPercent();
        config = readerConfig == null ? new ReaderConfig() : readerConfig;
        if (!loaded && sections.isEmpty()) return;
        render(percent);
    }

    public void setReadingMode(ReadingMode mode) {
        if (mode == null || mode == config.getReadingMode()) return;
        float percent = getCurrentPosition().getPercent();
        config.setReadingMode(mode);
        if (!loaded && sections.isEmpty()) return;
        render(percent);
    }

    private void render(float restorePercent) {
        if (webView == null) return;
        loaded = false;
        long generation = ++renderGeneration;
        activeRenderUrl = "https://lindenread.invalid/render/" + generation + "/";
        webView.stopLoading();
        webView.loadDataWithBaseURL(activeRenderUrl, createHtml(), "text/html", "UTF-8", null);
        webView.setTag(ru.university.lindenread.R.id.reader_container, restorePercent);
    }

    /** Called by each format's WebViewClient when the main document finishes loading. */
    public void onPageFinished() { onPageFinished(activeRenderUrl); }

    public void onPageFinished(String url) {
        if (webView == null || closed || url == null || !url.equals(activeRenderUrl)) return;
        final long generation = renderGeneration;
        webView.postVisualStateCallback(generation, new WebView.VisualStateCallback() {
            @Override public void onComplete(long requestId) {
                if (closed || generation != renderGeneration || !url.equals(activeRenderUrl)) return;
                loaded = true;
                Object restore = webView.getTag(ru.university.lindenread.R.id.reader_container);
                float percent = restore instanceof Float ? (Float) restore : 0f;
                webView.setTag(ru.university.lindenread.R.id.reader_container, null);
                if (pendingPosition != null) {
                    ReaderPosition toRestore = pendingPosition;
                    pendingPosition = null;
                    restorePosition(toRestore);
                } else seekToPercent(percent);
                dispatchPosition();
                Runnable ready = readyListener;
                readyListener = null;
                if (ready != null) ready.run();
            }
        });
    }

    public void seekToPage(int index) {
        if (!loaded || webView == null || getPageCount() <= 0) return;
        int page = clamp(index, 0, getPageCount() - 1);
        if (isPageMode()) {
            webView.scrollTo(page * Math.max(1, webView.getWidth()), 0);
        } else {
            webView.scrollTo(0, page * Math.max(1, webView.getHeight()));
        }
        dispatchPosition();
    }

    public void seekToSection(int index) {
        if (!loaded || sections.isEmpty()) return;
        int section = clamp(index, 0, sections.size() - 1);
        String script = "(function(){var e=document.querySelectorAll('.reader-chapter')[" + section + "];if(e)e.scrollIntoView();})()";
        webView.evaluateJavascript(script, value -> dispatchPosition());
    }

    public void turnPage(int delta) {
        if (!loaded || !isPageMode()) return;
        int page = getCurrentPosition().getPageIndex() + delta;
        seekToPage(page);
    }

    public void seekToPercent(float percent) {
        if (!loaded || webView == null) return;
        float fraction = Math.max(0f, Math.min(100f, percent)) / 100f;
        if (isPageMode()) {
            int width = Math.max(1, webView.getWidth());
            int max = Math.max(0, horizontalRange() - width);
            webView.scrollTo(Math.round(max * fraction), 0);
        } else {
            int max = Math.max(0, verticalRange() - webView.getHeight());
            webView.scrollTo(0, Math.round(max * fraction));
        }
        dispatchPosition();
    }

    public void loadPosition(ReaderPosition position) {
        if (position == null) return;
        if (!loaded) { pendingPosition = position; return; }
        restorePosition(position);
    }

    private void restorePosition(ReaderPosition position) {
        String locator = position.getLocator();
        if (isPageMode() && locator != null && locator.startsWith("page:")) {
            seekToPage(position.getPageIndex());
        } else if (!isPageMode() && locator != null && locator.startsWith("scroll:")) {
            int y = parsePosition(locator.substring(7), position.getPageIndex());
            webView.scrollTo(0, Math.max(0, y));
        } else seekToPercent(position.getPercent());
        dispatchPosition();
    }

    public ReaderPosition getCurrentPosition() {
        if (webView == null) return new ReaderPosition(0, "scroll:0", 0f);
        if (isPageMode()) {
            int width = Math.max(1, webView.getWidth());
            int maxOffset = Math.max(0, horizontalRange() - width);
            int offset = Math.min(maxOffset, Math.max(0, webView.getScrollX()));
            int page = Math.max(0, Math.round((float) offset / width));
            float percent = maxOffset == 0 ? 0f : 100f * offset / maxOffset;
            return new ReaderPosition(page, "page:" + page + ";offset:" + offset, Math.min(100f, percent));
        }
        int height = Math.max(1, webView.getHeight());
        int max = Math.max(0, verticalRange() - height);
        int y = Math.min(max, Math.max(0, webView.getScrollY()));
        int page = y == max && max > 0 ? Math.max(0, getPageCount() - 1) : y / height;
        float percent = max == 0 ? 0f : 100f * y / max;
        return new ReaderPosition(page, "scroll:" + y, Math.min(100f, percent));
    }

    public int getPageCount() {
        if (!loaded || webView == null) return 0;
        int viewport = isPageMode() ? webView.getWidth() : webView.getHeight();
        if (viewport <= 0) return 0;
        int range = isPageMode() ? horizontalRange() : verticalRange();
        if (range <= 0) return 0;
        return Math.max(1, (range + viewport - 1) / viewport);
    }

    private void dispatchPosition() {
        if (closed || !loaded || positionListener == null) return;
        pendingReport = getCurrentPosition();
        lastKnownPosition = pendingReport;
        if (webView != null) {
            webView.removeCallbacks(reportRunnable);
            webView.postDelayed(reportRunnable, 120);
        } else reportRunnable.run();
    }

    public void close() {
        closed = true;
        loaded = false;
        pendingPosition = null;
        readyListener = null;
        if (webView != null) webView.removeCallbacks(reportRunnable);
    }

    private int horizontalRange() {
        return webView instanceof ReaderWebView ? ((ReaderWebView) webView).getHorizontalRange() : webView.getWidth();
    }
    private int verticalRange() {
        if (webView instanceof ReaderWebView) return ((ReaderWebView) webView).getVerticalRange();
        return Math.max(webView.getHeight(), Math.round(webView.getContentHeight() * webView.getScale()));
    }

    private String createHtml() {
        String bg = "#F8F5FA", fg = "#2B2035";
        ReaderTheme theme = config.getTheme();
        if (theme == ReaderTheme.SEPIA) { bg = "#F4ECD8"; fg = "#4A3E3D"; }
        else if (theme == ReaderTheme.DARK) { bg = "#241B35"; fg = "#F8F5FA"; }
        else if (theme == ReaderTheme.NIGHT) { bg = "#000000"; fg = "#FFE2CA"; }
        String alignment = config.getTextAlignment() == TextAlignment.LEFT ? "left" : "justify";
        int margin = Math.max(0, config.getMarginPaddingDp());
        StringBuilder styles = new StringBuilder();
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < sections.size(); i++) {
            String section = sections.get(i) == null ? "" : sections.get(i);
            String base = i < baseUrls.size() ? baseUrls.get(i) : null;
            String normalized = extractBody(section);
            normalized = resolveResources(normalized, base);
            Matcher styleMatcher = Pattern.compile("(?is)<style\\b[^>]*>.*?</style>").matcher(section);
            while (styleMatcher.find()) styles.append(styleMatcher.group());
            Matcher linkMatcher = Pattern.compile("(?is)<link\\b(?=[^>]*rel\\s*=\\s*['\\\"]?stylesheet)(?=[^>]*href\\s*=\\s*['\\\"]([^'\\\"]+))[^>]*>").matcher(section);
            while (linkMatcher.find()) styles.append(resolveResources(linkMatcher.group(), base));
            body.append("<section class=\"reader-chapter\">").append(normalized).append("</section>");
        }
        boolean paged = isPageMode();
        String layout = paged
                ? "html,body{height:100%;overflow-x:auto;overflow-y:hidden}body{height:100vh;padding:8px 0;box-sizing:border-box;-webkit-column-width:100vw;column-width:100vw;-webkit-column-gap:0;column-gap:0;-webkit-column-fill:auto;column-fill:auto;overflow-x:auto;overflow-y:hidden}.reader-chapter{break-inside:auto;break-before:column;padding:0 " + margin + "px;box-sizing:border-box}.reader-chapter:first-child{break-before:auto}"
                : "html,body{min-height:100%;}body{padding:8px " + margin + "px;box-sizing:border-box}.reader-chapter{margin:0 auto 1.4em;max-width:48em}";
        String css = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, maximum-scale=1\"><style>"
                + "html,body{margin:0;background:" + bg + ";color:" + fg + ";font-family:" + safeFont(config.getFontFamily()) + ";font-size:" + config.getFontSizeSp() + "px;line-height:" + config.getLineHeightRatio() + ";}"
                + "body{text-align:" + alignment + ";word-wrap:break-word;}p{margin:0 0 .65em;text-indent:1.2em;}h1,h2,h3{text-align:center;color:#F28B38;}img{max-width:100%;height:auto;display:block;margin:10px auto;}blockquote{margin:1em 1.5em;}"
                + layout + "</style>";
        return "<!doctype html><html><head>" + css + styles + "</head><body>" + body + "</body></html>";
    }

    private static String extractBody(String html) {
        String normalized = html.replaceFirst("(?is)^\\s*<\\?xml[^>]*>\\s*", "");
        Matcher body = Pattern.compile("(?is)<body\\b[^>]*>(.*?)</body>").matcher(normalized);
        if (body.find()) normalized = body.group(1);
        normalized = normalized.replaceAll("(?is)<head\\b[^>]*>.*?</head>", "");
        normalized = normalized.replaceAll("(?is)</?html\\b[^>]*>", "");
        return normalized;
    }

    private static String resolveResources(String html, String base) {
        if (base == null || base.isEmpty()) return html;
        Matcher matcher = Pattern.compile("(?is)\\b(src|href)=(['\\\"])(.*?)\\2").matcher(html);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            String value = matcher.group(3);
            String resolved = value;
            if (!value.startsWith("#") && !value.startsWith("/") && !value.matches("(?i)^[a-z][a-z0-9+.-]*:.*")) {
                try { resolved = java.net.URI.create(base).resolve(value).normalize().toString(); }
                catch (Exception ignored) { }
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(matcher.group(1) + "=" + matcher.group(2) + resolved + matcher.group(2)));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String safeFont(String font) {
        if (font == null || !font.matches("[A-Za-z0-9 ,_-]+")) return "sans-serif";
        return font;
    }
    private static int parsePosition(String value, int fallback) { try { return Integer.parseInt(value); } catch (Exception ignored) { return Math.max(0, fallback); } }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(value, max)); }
}
