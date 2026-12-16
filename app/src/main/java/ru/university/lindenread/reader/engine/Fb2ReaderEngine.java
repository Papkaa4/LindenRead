package ru.university.lindenread.reader.engine;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceResponse;
import java.io.FileInputStream;

import java.util.List;

import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;
import ru.university.lindenread.reader.parser.Fb2Parser;
import ru.university.lindenread.common.AppExecutors;

public class Fb2ReaderEngine implements ReaderEngine {

    private final WebView webView;
    private final ReaderWebViewController controller;
    private Fb2Parser.Fb2Data fb2Data;
    private ReaderConfig currentConfig = new ReaderConfig();

    public Fb2ReaderEngine(WebView webView) {
        this.webView = webView;
        this.controller = new ReaderWebViewController(webView);
        setupWebView();
    }

    private void setupWebView() {
        if (webView != null) {
            webView.getSettings().setJavaScriptEnabled(false);
            webView.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView view, String url) { controller.onPageFinished(url); }
                @Override public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                    Uri resourceUri = Uri.parse(url);
                    if (!"fb2-image".equals(resourceUri.getScheme()) || fb2Data == null) return super.shouldInterceptRequest(view, url);
                    String id = resourceUri.getHost();
                    java.io.File image = fb2Data.images.get(id);
                    if (image == null || !image.isFile()) return new WebResourceResponse("text/plain", "UTF-8", new java.io.ByteArrayInputStream(new byte[0]));
                    String mime = fb2Data.imageMimeTypes.get(id);
                    if (mime == null) mime = "image/jpeg";
                    try { return new WebResourceResponse(mime, null, new FileInputStream(image)); }
                    catch (Exception ignored) { return new WebResourceResponse("text/plain", "UTF-8", new java.io.ByteArrayInputStream(new byte[0])); }
                }
            });
        }
    }

    @Override
    public void openBook(Context context, BookFile file, EngineCallback callback) {
        AppExecutors.getInstance().diskIO().execute(() -> {
        try {
            Uri uri = Uri.parse(file.getFilePathOrUri());
            Fb2Parser.Fb2Data parsed = Fb2Parser.parseFb2(context, uri);

            AppExecutors.getInstance().mainThread().execute(() -> {
                this.fb2Data = parsed;
                controller.setReadyListener(() -> { if (callback != null) callback.onEngineReady(controller.getPageCount()); });
                controller.setDocument(fb2Data.sectionsHtml, null, currentConfig);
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

    @Override
    public List<TocItem> getTableOfContents() {
        return fb2Data != null ? fb2Data.tocItems : null;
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

