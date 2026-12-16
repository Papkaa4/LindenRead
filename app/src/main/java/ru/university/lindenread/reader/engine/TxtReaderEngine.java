package ru.university.lindenread.reader.engine;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

import ru.university.lindenread.common.EncodingDetector;
import ru.university.lindenread.common.AppExecutors;
import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;

public class TxtReaderEngine implements ReaderEngine {

    private static final int CHUNK_SIZE = 20000;
    private final WebView webView;
    private final ReaderWebViewController controller;
    private final List<String> textChunks = new ArrayList<>();
    private final List<TocItem> tocItems = new ArrayList<>();
    private ReaderConfig currentConfig = new ReaderConfig();

    public TxtReaderEngine(WebView webView) {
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
            textChunks.clear();
            tocItems.clear();

            Charset encoding;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                encoding = EncodingDetector.detectEncoding(is);
            }

            try (InputStream is = context.getContentResolver().openInputStream(uri);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is, encoding))) {

                StringBuilder currentChunk = new StringBuilder();
                String line;
                Pattern chapterPattern = Pattern.compile("(?i)^(глава|chapter|часть|раздел)\\s+\\d+.*");

                while ((line = reader.readLine()) != null) {
                    Matcher matcher = chapterPattern.matcher(line.trim());
                    if (matcher.matches()) {
                        tocItems.add(new TocItem(line.trim(), "", textChunks.size(), 0));
                    }

                    if (line.trim().isEmpty()) {
                        currentChunk.append("<br/>");
                    } else {
                        currentChunk.append("<p>").append(escapeHtml(line)).append("</p>");
                    }

                    if (currentChunk.length() >= CHUNK_SIZE) {
                        textChunks.add(currentChunk.toString());
                        currentChunk = new StringBuilder();
                    }
                }
                if (currentChunk.length() > 0) {
                    textChunks.add(currentChunk.toString());
                }
            }

            if (textChunks.isEmpty()) {
                textChunks.add("<p>Пустой текстовый файл</p>");
            }

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (webView == null) return;
                controller.setReadyListener(() -> { if (callback != null) callback.onEngineReady(controller.getPageCount()); });
                controller.setDocument(textChunks, null, currentConfig);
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
        return tocItems;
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



    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

