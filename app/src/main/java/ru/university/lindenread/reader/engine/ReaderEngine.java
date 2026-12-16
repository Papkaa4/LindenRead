package ru.university.lindenread.reader.engine;

import android.content.Context;

import java.util.List;

import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;
import ru.university.lindenread.reader.model.ReadingMode;

public interface ReaderEngine {

    interface EngineCallback {
        void onEngineReady(int totalPagesOrSections);
        void onError(Throwable throwable);
        void onPositionChanged(ReaderPosition newPosition);
    }

    void openBook(Context context, BookFile file, EngineCallback callback);
    void loadPosition(ReaderPosition position);
    /** Supplies saved progress before rendering so the engine can show the saved location first. */
    default void setInitialPosition(ReaderPosition position) { loadPosition(position); }
    void seekToPage(int pageIndex);
    /** Navigate to a table-of-contents entry; its index is format-specific, not a logical page. */
    default void seekToSection(int sectionIndex) { seekToPage(sectionIndex); }
    default void setPositionListener(java.util.function.Consumer<ReaderPosition> listener) { }
    List<TocItem> getTableOfContents();
    void applyConfig(ReaderConfig config);
    default void setReadingMode(ReadingMode mode) { }
    default void seekToPercent(float percent) {
        seekToPage(Math.round(Math.max(0f, Math.min(100f, percent))));
    }
    default void turnPage(int delta) {
        seekToPage(getCurrentPosition().getPageIndex() + delta);
    }
    default int getTotalPages() { return 0; }
    ReaderPosition getCurrentPosition();
    void close();
}
