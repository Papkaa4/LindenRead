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
import ru.university.lindenread.reader.parser.MobiParser;
import ru.university.lindenread.common.AppExecutors;

public class MobiReaderEngine implements ReaderEngine {

    private final WebView webView;
    private final ReaderWebViewController controller;
    private MobiParser.MobiData mobiData;
    private ReaderConfig currentConfig = new ReaderConfig();

    public MobiReaderEngine(WebView webView) {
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
                    android.net.Uri resourceUri = android.net.Uri.parse(url);
                    if (!"mobi-image".equals(resourceUri.getScheme()) || mobiData == null) return super.shouldInterceptRequest(view, url);
                    try {
                        int record = Integer.parseInt(resourceUri.getHost());
                        java.io.File image = mobiData.images.get(record);
                        if (image == null || !image.isFile()) return emptyImage();
                        String mime = mobiData.imageMimeTypes.get(record);
                        return new WebResourceResponse(mime == null ? "application/octet-stream" : mime, null, new FileInputStream(image));
                    } catch (Exception ignored) { return emptyImage(); }
                }
                private WebResourceResponse emptyImage() {
                    return new WebResourceResponse("text/plain", "UTF-8", new java.io.ByteArrayInputStream(new byte[0]));
                }
            });
        }
    }

    @Override
    public void openBook(Context context, BookFile file, EngineCallback callback) {
        AppExecutors.getInstance().diskIO().execute(() -> {
        try {
            Uri uri = Uri.parse(file.getFilePathOrUri());
            MobiParser.MobiData parsed = MobiParser.parseMobi(context, uri);

            AppExecutors.getInstance().mainThread().execute(() -> {
                this.mobiData = parsed;
                controller.setReadyListener(() -> { if (callback != null) callback.onEngineReady(controller.getPageCount()); });
                controller.setDocument(mobiData.textChunks, null, currentConfig);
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
        return mobiData != null ? mobiData.tocItems : null;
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

