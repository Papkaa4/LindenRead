package ru.university.lindenread.reader.engine;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;
import ru.university.lindenread.reader.parser.EpubParser;
import ru.university.lindenread.common.AppExecutors;

public class EpubReaderEngine implements ReaderEngine {

    private final WebView webView;
    private final ReaderWebViewController controller;
    private EpubParser.EpubData epubData;
    private ReaderConfig currentConfig = new ReaderConfig();

    public EpubReaderEngine(WebView webView) {
        this.webView = webView;
        this.controller = new ReaderWebViewController(webView);
        setupWebView();
    }

    private void setupWebView() {
        if (webView != null) {
            webView.getSettings().setJavaScriptEnabled(true);
            webView.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView view, String url) { controller.onPageFinished(url); }
            });
        }
    }

    @Override
    public void openBook(Context context, BookFile file, EngineCallback callback) {
        AppExecutors.getInstance().diskIO().execute(() -> {
        try {
            Uri uri = Uri.parse(file.getFilePathOrUri());
            EpubParser.EpubData parsed = EpubParser.parseEpub(context, uri);

            AppExecutors.getInstance().mainThread().execute(() -> {
                this.epubData = parsed;
                if (webView == null) return;
                webView.setWebViewClient(createEpubWebViewClient());
                List<String> chapters = new ArrayList<>();
                List<String> bases = new ArrayList<>();
                for (String href : epubData.spineHrefs) {
                    byte[] bytes = epubData.htmlResources.get(href);
                    chapters.add(bytes == null ? "" : new String(bytes, StandardCharsets.UTF_8));
                    int slash = href.lastIndexOf('/');
                    String directory = slash < 0 ? "" : href.substring(0, slash + 1);
                    bases.add("https://lindenread.invalid/" + directory);
                }
                controller.setReadyListener(() -> { if (callback != null) callback.onEngineReady(controller.getPageCount()); });
                controller.setDocument(chapters, bases, currentConfig);
            });
        } catch (Exception e) {
            AppExecutors.getInstance().mainThread().execute(() -> { if (callback != null) callback.onError(e); });
        }
        });
    }

    @Override
    public void loadPosition(ReaderPosition position) {
        controller.loadPosition(position);
    }

    @Override
    public void seekToPage(int pageIndex) {
        controller.seekToPage(pageIndex);
    }

    @Override public void seekToSection(int sectionIndex) { controller.seekToSection(sectionIndex); }

    private WebViewClient createEpubWebViewClient() {
        return new WebViewClient() {
                @Override public void onPageFinished(WebView view, String url) { controller.onPageFinished(url); }
                @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                    try {
                        android.net.Uri requested = android.net.Uri.parse(url);
                        String path = requested.getPath();
                        if (path == null) return super.shouldInterceptRequest(view, url);
                        String normalized = java.net.URLDecoder.decode(path.startsWith("/") ? path.substring(1) : path, "UTF-8");
                        byte[] resource = epubData.htmlResources.get(normalized);
                        if (resource == null) return super.shouldInterceptRequest(view, url);
                        String mime = normalized.endsWith(".css") ? "text/css"
                                : normalized.endsWith(".png") ? "image/png"
                                : normalized.endsWith(".jpg") || normalized.endsWith(".jpeg") ? "image/jpeg"
                                : normalized.endsWith(".gif") ? "image/gif" : "application/octet-stream";
                        return new android.webkit.WebResourceResponse(mime, "UTF-8", new java.io.ByteArrayInputStream(resource));
                    } catch (Exception ignored) { return super.shouldInterceptRequest(view, url); }
                }
            };
    }

    @Override
    public List<TocItem> getTableOfContents() {
        return epubData != null ? epubData.tocItems : null;
    }

    @Override
    public void applyConfig(ReaderConfig config) {
        if (config != null) {
            this.currentConfig = config;
            controller.applyConfig(config);
        }
    }

    @Override public void setReadingMode(ru.university.lindenread.reader.model.ReadingMode mode) { controller.setReadingMode(mode); }
    @Override public void seekToPercent(float percent) { controller.seekToPercent(percent); }
    @Override public int getTotalPages() { return controller.getPageCount(); }
    @Override public void setPositionListener(java.util.function.Consumer<ReaderPosition> listener) { controller.setPositionListener(listener); }

    @Override
    public ReaderPosition getCurrentPosition() {
        return controller.getCurrentPosition();
    }

    @Override
    public void close() {
        controller.close();
        if (webView != null) {
            webView.loadUrl("about:blank");
        }
    }

}

