package ru.university.lindenread.reader.engine;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.List;

import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;
import ru.university.lindenread.reader.parser.DocxParser;
import ru.university.lindenread.common.AppExecutors;

public class DocxReaderEngine implements ReaderEngine {

    private final WebView webView;
    private final ReaderWebViewController controller;
    private DocxParser.DocxData docxData;
    private ReaderConfig currentConfig = new ReaderConfig();

    public DocxReaderEngine(WebView webView) {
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
            DocxParser.DocxData parsed = DocxParser.parseDocx(context, uri);

            AppExecutors.getInstance().mainThread().execute(() -> {
                this.docxData = parsed;
                controller.setReadyListener(() -> { if (callback != null) callback.onEngineReady(controller.getPageCount()); });
                controller.setDocument(docxData.paragraphsHtml, null, currentConfig);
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
        return docxData != null ? docxData.tocItems : null;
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

