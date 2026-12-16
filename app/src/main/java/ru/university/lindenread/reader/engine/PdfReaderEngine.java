package ru.university.lindenread.reader.engine;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import ru.university.lindenread.common.AppExecutors;
import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;

public class PdfReaderEngine implements ReaderEngine {
    private final ImageView imageView;
    private final TextView pageLabel;
    private final AtomicInteger renderRequest = new AtomicInteger();
    private volatile boolean closed;
    private ParcelFileDescriptor pfd;
    private PdfRenderer pdfRenderer;
    private int totalPages;
    private int currentPageIndex;
    private int initialPageIndex;
    private Context context;
    private java.util.function.Consumer<ReaderPosition> positionListener;

    public PdfReaderEngine(ImageView imageView) { this(imageView, null); }
    public PdfReaderEngine(ImageView imageView, TextView pageLabel) {
        this.imageView = imageView;
        this.pageLabel = pageLabel;
    }

    @Override public void openBook(Context context, BookFile file, EngineCallback callback) {
        this.context = context.getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                String path = file.getFilePathOrUri();
                Uri uri = Uri.parse(path);
                pfd = "file".equalsIgnoreCase(uri.getScheme())
                        ? ParcelFileDescriptor.open(new File(uri.getPath()), ParcelFileDescriptor.MODE_READ_ONLY)
                        : uri.getScheme() == null
                            ? ParcelFileDescriptor.open(new File(path), ParcelFileDescriptor.MODE_READ_ONLY)
                            : this.context.getContentResolver().openFileDescriptor(uri, "r");
                if (pfd == null) throw new IllegalStateException("Не удалось открыть PDF-файл");
                pdfRenderer = new PdfRenderer(pfd);
                totalPages = pdfRenderer.getPageCount();
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (closed) return;
                    if (totalPages == 0) {
                        if (callback != null) callback.onError(new IllegalStateException("PDF не содержит страниц"));
                        return;
                    }
                    seekToPage(initialPageIndex);
                    if (callback != null) callback.onEngineReady(totalPages);
                });
                if (closed) close();
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> { if (callback != null) callback.onError(e); });
            }
        });
    }

    @Override public void setInitialPosition(ReaderPosition position) {
        if (position != null) initialPageIndex = Math.max(0, position.getPageIndex());
    }
    @Override public void loadPosition(ReaderPosition position) { if (position != null) seekToPage(position.getPageIndex()); }
    @Override public void setPositionListener(java.util.function.Consumer<ReaderPosition> listener) { positionListener = listener; }

    @Override public void seekToPage(int pageIndex) {
        PdfRenderer renderer = pdfRenderer;
        if (renderer == null || totalPages == 0 || closed) return;
        final int target = Math.max(0, Math.min(pageIndex, totalPages - 1));
        currentPageIndex = target;
        if (positionListener != null) positionListener.accept(getCurrentPosition());
        final int request = renderRequest.incrementAndGet();
        AppExecutors.getInstance().mainThread().execute(() -> {
            if (pageLabel != null && !closed) {
                pageLabel.setText("Страница " + (target + 1) + " из " + totalPages);
                pageLabel.setVisibility(View.VISIBLE);
            }
        });
        AppExecutors.getInstance().diskIO().execute(() -> {
            Bitmap bitmap = null;
            PdfRenderer.Page page = null;
            try {
                synchronized (renderer) {
                    page = renderer.openPage(target);
                    int viewWidth = imageView != null ? imageView.getWidth() : 0;
                    int viewHeight = imageView != null ? imageView.getHeight() : 0;
                    if (viewWidth <= 0 || viewHeight <= 0) {
                        android.util.DisplayMetrics metrics = context.getResources().getDisplayMetrics();
                        viewWidth = metrics.widthPixels;
                        viewHeight = metrics.heightPixels;
                    }
                    float scale = Math.min((float) viewWidth / page.getWidth(), (float) viewHeight / page.getHeight());
                    scale = Math.max(0.5f, Math.min(scale * context.getResources().getDisplayMetrics().density, 3.0f));
                    bitmap = Bitmap.createBitmap(Math.max(1, (int) (page.getWidth() * scale)),
                            Math.max(1, (int) (page.getHeight() * scale)), Bitmap.Config.ARGB_8888);
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                }
                Bitmap rendered = bitmap;
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (!closed && request == renderRequest.get() && imageView != null) imageView.setImageBitmap(rendered);
                    else rendered.recycle();
                });
            } catch (Exception e) {
                if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
            } finally {
                if (page != null) {
                    synchronized (renderer) { page.close(); }
                }
            }
        });
    }

    @Override public List<TocItem> getTableOfContents() {
        List<TocItem> items = new ArrayList<>();
        for (int i = 0; i < totalPages; i++) items.add(new TocItem("Страница " + (i + 1), "", i, 0));
        return items;
    }
    @Override public void applyConfig(ReaderConfig config) { seekToPage(currentPageIndex); }
    @Override public void seekToPercent(float percent) { seekToPage(Math.round(Math.max(0f, Math.min(100f, percent)) * Math.max(0, totalPages - 1) / 100f)); }
    @Override public int getTotalPages() { return totalPages; }
    @Override public ReaderPosition getCurrentPosition() {
        float percent = totalPages > 1 ? (100f * currentPageIndex / (totalPages - 1)) : (totalPages == 1 ? 100f : 0f);
        return new ReaderPosition(currentPageIndex, "page_" + (currentPageIndex + 1), percent);
    }
    @Override public void close() {
        closed = true;
        renderRequest.incrementAndGet();
        if (imageView != null) imageView.setImageDrawable(null);
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                PdfRenderer renderer = pdfRenderer;
                if (renderer != null) synchronized (renderer) {
                    renderer.close();
                    if (pdfRenderer == renderer) pdfRenderer = null;
                }
            }
            catch (Exception ignored) { }
            try { if (pfd != null) { pfd.close(); pfd = null; } }
            catch (Exception ignored) { }
        });
    }
}
