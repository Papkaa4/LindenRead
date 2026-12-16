package ru.university.lindenread.presentation.reader;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.MotionEvent;
import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.view.GestureDetector;
import android.view.ViewConfiguration;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

import ru.university.lindenread.R;
import ru.university.lindenread.common.AppExecutors;
import ru.university.lindenread.common.Constants;
import ru.university.lindenread.common.ReaderSettingsStore;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.entity.ReadingProgressEntity;
import ru.university.lindenread.databinding.ActivityReaderBinding;
import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.ReaderEngineFactory;
import ru.university.lindenread.reader.engine.ReaderEngine;
import ru.university.lindenread.reader.engine.ReaderWebView;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;
import ru.university.lindenread.reader.model.ReaderTheme;
import ru.university.lindenread.reader.model.ReadingMode;
import ru.university.lindenread.reader.model.TextAlignment;

public class ReaderActivity extends AppCompatActivity {

    private static final String TAG = "LindenRead_Reader";
    private ActivityReaderBinding binding;
    private ReaderViewModel viewModel;
    private ReaderEngine readerEngine;
    private BookFile currentBookFile;
    private ReaderConfig currentConfig = new ReaderConfig();
    private boolean isControlsVisible = true;
    private boolean progressRestoreComplete;
    private boolean readerClosing;
    private int totalPages;
    private boolean isSeekingProgress;
    private long lastProgressPersistAt;
    private static final long PROGRESS_PERSIST_INTERVAL_MS = 5000L;
    private final Handler progressHandler = new Handler(Looper.getMainLooper());
    private long pendingProgressFileId = -1;
    private ReaderPosition pendingProgress;
    private final Runnable persistProgressRunnable = this::persistPendingProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        binding = ActivityReaderBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        currentConfig = ReaderSettingsStore.load(this);
        isControlsVisible = true;

        long bookId = getIntent().getLongExtra(Constants.EXTRA_BOOK_ID, -1);

        binding.readerToolbar.setNavigationOnClickListener(v -> finish());
        binding.btnReaderToc.setOnClickListener(v -> showTocBottomSheet());
        binding.btnReaderSettings.setOnClickListener(v -> showSettingsBottomSheet());
        binding.btnReaderMode.setOnClickListener(v -> toggleReadingMode());

        binding.seekbarReaderProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && readerEngine != null && totalPages > 0) {
                    isSeekingProgress = true;
                    updateProgressPreview(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { isSeekingProgress = true; }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                isSeekingProgress = false;
                if (readerEngine != null && totalPages > 0) {
                    readerEngine.seekToPage(Math.max(0, Math.min(totalPages - 1, seekBar.getProgress())));
                }
            }
        });
        updateModeButton();

        viewModel = new ViewModelProvider(this).get(ReaderViewModel.class);
        if (bookId != -1) {
            viewModel.getBookById(bookId).observe(this, book -> {
                if (book != null && book.getFiles() != null && !book.getFiles().isEmpty()) {
                    binding.readerToolbar.setTitle(book.getTitle());
                    if (readerEngine == null) {
                        long requestedFileId = getIntent().getLongExtra(Constants.EXTRA_FILE_ID, -1);
                        this.currentBookFile = book.getFiles().get(0);
                        if (requestedFileId >= 0) for (BookFile candidate : book.getFiles()) {
                            if (candidate.getId() == requestedFileId) { this.currentBookFile = candidate; break; }
                        }
                        initEngineForFile(currentBookFile);
                    }
                }
            });
        }
    }

    private void initEngineForFile(BookFile file) {
        BookFileType fileType = file.getFileType();
        View contentView;
        WebView webView = null;
        ImageView imageView = null;

        if (fileType == BookFileType.PDF) {
            imageView = new ImageView(this);
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            contentView = imageView;
        } else {
            webView = new ReaderWebView(this);
            contentView = webView;
        }

        binding.readerContainer.removeAllViews();
        binding.readerContainer.addView(contentView);

        readerEngine = ReaderEngineFactory.createEngine(fileType, webView, imageView,
                fileType == BookFileType.PDF ? binding.tvReaderProgressText : null);
        currentConfig = ReaderSettingsStore.loadForFile(this, file.getId());
        readerEngine.applyConfig(currentConfig);
        if (fileType != BookFileType.PDF) readerEngine.setReadingMode(currentConfig.getReadingMode());
        readerEngine.setPositionListener(position -> {
            if (!isSeekingProgress) syncPageSlider(position);
            if (fileType != BookFileType.PDF && !isSeekingProgress) updateProgressLabel(position);
            saveCurrentProgress(file.getId(), position);
        });
        if (imageView != null || webView != null) {
            final GestureDetector gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDown(MotionEvent e) { return true; }
                @Override public boolean onSingleTapUp(MotionEvent event) {
                    float fraction = event.getX() / Math.max(1f, binding.readerContainer.getWidth());
                    String method = ReaderSettingsStore.getTurnMethod(ReaderActivity.this);
                    if (isPagedMode() && !"swipe".equals(method) && fraction < 0.22f) readerEngine.turnPage(-1);
                    else if (isPagedMode() && !"swipe".equals(method) && fraction > 0.78f) readerEngine.turnPage(1);
                    else if (isPagedMode()) toggleControls();
                    else if (fraction > 0.22f && fraction < 0.78f) toggleControls();
                    return true;
                }
                @Override public boolean onFling(android.view.MotionEvent e1, android.view.MotionEvent e2, float velocityX, float velocityY) {
                    float distanceX = e2.getX() - e1.getX();
                    float distanceY = e2.getY() - e1.getY();
                    int threshold = ViewConfiguration.get(ReaderActivity.this).getScaledPagingTouchSlop() * 2;
                    String method = ReaderSettingsStore.getTurnMethod(ReaderActivity.this);
                    if (isPagedMode() && !"tap".equals(method) && Math.abs(distanceX) > Math.abs(distanceY) && Math.abs(distanceX) > threshold) {
                        readerEngine.turnPage(distanceX < 0 ? 1 : -1);
                        return true;
                    }
                    return false;
                }
            });
            View touchTarget = imageView != null ? imageView : webView;
            touchTarget.setOnTouchListener((v, event) -> {
                boolean handled = gestures.onTouchEvent(event);
                return isPagedMode() ? handled : false;
            });
        }
        restorePositionBeforeOpening(file);
    }

    private void restorePositionBeforeOpening(BookFile file) {
        if (!ReaderSettingsStore.restoreLastPosition(this)) {
            progressRestoreComplete = true;
            openBook(file);
            return;
        }
        AppExecutors.getInstance().diskIO().execute(() -> {
            ReadingProgressEntity saved = null;
            try {
                saved = AppDatabase.getInstance(getApplicationContext()).progressDao().getProgressByFileIdSync(file.getId());
            } catch (Exception error) {
                Log.e(TAG, "Failed to read saved reading progress", error);
            }
            ReadingProgressEntity initialProgress = saved;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (readerEngine == null || readerClosing || isFinishing() || isDestroyed()) return;
                if (initialProgress != null) {
                    ReaderPosition position = new ReaderPosition(initialProgress.lastPositionIndex,
                            initialProgress.lastPositionLocator, initialProgress.percentCompleted);
                    if (file.getFileType() != BookFileType.PDF
                            && !ReaderSettingsStore.hasFileOverride(ReaderActivity.this, file.getId())) {
                        if (position.getLocator() != null && position.getLocator().startsWith("page:")) {
                            currentConfig.setReadingMode(ReadingMode.PAGED);
                        } else if (position.getLocator() != null && position.getLocator().startsWith("scroll:")) {
                            currentConfig.setReadingMode(ReadingMode.SCROLL);
                        }
                        readerEngine.applyConfig(currentConfig);
                        readerEngine.setReadingMode(currentConfig.getReadingMode());
                        updateModeButton();
                    }
                    readerEngine.setInitialPosition(position);
                }
                // A stored locator is attached before parsing/rendering so the first visible frame
                // can be the saved position instead of rendering the document start and seeking later.
                progressRestoreComplete = true;
                openBook(file);
            });
        });
    }

    private void openBook(BookFile file) {
        readerEngine.openBook(this, file, new ReaderEngine.EngineCallback() {
            @Override
            public void onEngineReady(int totalPagesOrSections) {
                totalPages = Math.max(0, readerEngine.getTotalPages());
                markOpened(file.getId(), file.getBookId(), totalPages);
                updateProgressLabel(readerEngine.getCurrentPosition());
                syncPageSlider(readerEngine.getCurrentPosition());
                updateModeButton();
                binding.readerToolbar.setVisibility(ReaderSettingsStore.showTopPanel(ReaderActivity.this) ? View.VISIBLE : View.GONE);
                binding.readerBottomBar.setVisibility(ReaderSettingsStore.showBottomPanel(ReaderActivity.this) ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(Throwable throwable) {
                Log.e(TAG, "Reader engine error: " + throwable.getMessage(), throwable);
                progressRestoreComplete = true;
                Toast.makeText(ReaderActivity.this, "Ошибка чтения файла: " + throwable.getMessage(), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onPositionChanged(ReaderPosition newPosition) { }
        });
    }

    private void markOpened(long fileId, long bookId, int pageCount) {
        long openedAt = System.currentTimeMillis();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                ru.university.lindenread.data.db.dao.BookDao dao = AppDatabase.getInstance(this).bookDao();
                dao.markFileOpened(fileId, openedAt, Math.max(0, pageCount));
                dao.markBookOpened(bookId, openedAt);
            } catch (Exception error) {
                Log.w(TAG, "Could not update last-opened timestamps", error);
            }
        });
    }

    private void saveCurrentProgress(long fileId, ReaderPosition position) {
        if (position == null || !progressRestoreComplete || readerClosing || !ReaderSettingsStore.autoSaveProgress(this)) return;
        pendingProgressFileId = fileId;
        pendingProgress = new ReaderPosition(position.getPageIndex(), position.getLocator(), position.getPercent());
        progressHandler.removeCallbacks(persistProgressRunnable);
        long elapsed = android.os.SystemClock.uptimeMillis() - lastProgressPersistAt;
        long delay = lastProgressPersistAt == 0 ? PROGRESS_PERSIST_INTERVAL_MS
                : Math.max(0L, PROGRESS_PERSIST_INTERVAL_MS - elapsed);
        progressHandler.postDelayed(persistProgressRunnable, delay);
    }

    private void persistPendingProgress() {
        final long fileId = pendingProgressFileId;
        final ReaderPosition position = pendingProgress;
        pendingProgressFileId = -1;
        pendingProgress = null;
        if (position == null || fileId < 0) return;
        lastProgressPersistAt = android.os.SystemClock.uptimeMillis();
        final int pageTotal = Math.max(0, totalPages);
        AppExecutors.getInstance().progressIO().execute(() -> {
            try {
                ReadingProgressEntity progressEntity = new ReadingProgressEntity();
                progressEntity.fileId = fileId;
                progressEntity.lastPositionIndex = position.getPageIndex();
                progressEntity.lastPositionLocator = position.getLocator();
                progressEntity.percentCompleted = position.getPercent();
                progressEntity.totalPagesOrChars = pageTotal;
                progressEntity.updatedAt = System.currentTimeMillis();
                AppDatabase.getInstance(this).progressDao().saveProgress(progressEntity);
            } catch (Exception e) {
                Log.e(TAG, "Failed to save reading progress", e);
            }
        });
    }

    private void showSettingsBottomSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_reader_settings, null);
        dialog.setContentView(view);

        ChipGroup cgThemes = view.findViewById(R.id.cg_reader_themes);
        ChipGroup cgModes = view.findViewById(R.id.cg_reader_mode);
        ChipGroup cgAlignment = view.findViewById(R.id.cg_reader_alignment);
        TextView tvFontSize = view.findViewById(R.id.tv_font_size_value);
        TextView tvLineSpacing = view.findViewById(R.id.tv_line_spacing_value);
        TextView tvMargin = view.findViewById(R.id.tv_margin_value);
        tvFontSize.setText(String.valueOf(currentConfig.getFontSizeSp()));
        tvLineSpacing.setText(String.format(java.util.Locale.getDefault(), "%.1f", currentConfig.getLineHeightRatio()));
        tvMargin.setText(String.valueOf(currentConfig.getMarginPaddingDp()));
        cgThemes.check(themeChipId(currentConfig.getTheme()));
        cgModes.check(currentConfig.getReadingMode() == ReadingMode.PAGED ? R.id.chip_mode_paged : R.id.chip_mode_scroll);
        cgAlignment.check(currentConfig.getTextAlignment() == TextAlignment.LEFT ? R.id.chip_alignment_left : R.id.chip_alignment_justify);

        cgThemes.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chip_theme_sepia)) {
                currentConfig.setTheme(ReaderTheme.SEPIA);
            } else if (checkedIds.contains(R.id.chip_theme_dark)) {
                currentConfig.setTheme(ReaderTheme.DARK);
            } else if (checkedIds.contains(R.id.chip_theme_night)) {
                currentConfig.setTheme(ReaderTheme.NIGHT);
            } else {
                currentConfig.setTheme(ReaderTheme.LIGHT);
            }
            applyReaderConfig();
        });

        cgModes.setOnCheckedStateChangeListener((group, checkedIds) -> {
            currentConfig.setReadingMode(checkedIds.contains(R.id.chip_mode_paged) ? ReadingMode.PAGED : ReadingMode.SCROLL);
            applyReaderConfig();
        });
        cgAlignment.setOnCheckedStateChangeListener((group, checkedIds) -> {
            currentConfig.setTextAlignment(checkedIds.contains(R.id.chip_alignment_left) ? TextAlignment.LEFT : TextAlignment.JUSTIFY);
            applyReaderConfig();
        });

        view.findViewById(R.id.btn_font_decrease).setOnClickListener(v -> {
            int current = currentConfig.getFontSizeSp();
            if (current > 12) {
                currentConfig.setFontSizeSp(current - 2);
                tvFontSize.setText(String.valueOf(currentConfig.getFontSizeSp()));
                applyReaderConfig();
            }
        });

        view.findViewById(R.id.btn_font_increase).setOnClickListener(v -> {
            int current = currentConfig.getFontSizeSp();
            if (current < 36) {
                currentConfig.setFontSizeSp(current + 2);
                tvFontSize.setText(String.valueOf(currentConfig.getFontSizeSp()));
                applyReaderConfig();
            }
        });

        view.findViewById(R.id.btn_line_spacing_decrease).setOnClickListener(v -> {
            currentConfig.setLineHeightRatio(Math.max(1.1f, currentConfig.getLineHeightRatio() - 0.1f));
            tvLineSpacing.setText(String.format(java.util.Locale.getDefault(), "%.1f", currentConfig.getLineHeightRatio()));
            applyReaderConfig();
        });
        view.findViewById(R.id.btn_line_spacing_increase).setOnClickListener(v -> {
            currentConfig.setLineHeightRatio(Math.min(2.0f, currentConfig.getLineHeightRatio() + 0.1f));
            tvLineSpacing.setText(String.format(java.util.Locale.getDefault(), "%.1f", currentConfig.getLineHeightRatio()));
            applyReaderConfig();
        });
        view.findViewById(R.id.btn_margin_decrease).setOnClickListener(v -> {
            currentConfig.setMarginPaddingDp(Math.max(8, currentConfig.getMarginPaddingDp() - 2));
            tvMargin.setText(String.valueOf(currentConfig.getMarginPaddingDp()));
            applyReaderConfig();
        });
        view.findViewById(R.id.btn_margin_increase).setOnClickListener(v -> {
            currentConfig.setMarginPaddingDp(Math.min(40, currentConfig.getMarginPaddingDp() + 2));
            tvMargin.setText(String.valueOf(currentConfig.getMarginPaddingDp()));
            applyReaderConfig();
        });

        dialog.show();
    }

    private int themeChipId(ReaderTheme theme) {
        if (theme == ReaderTheme.SEPIA) return R.id.chip_theme_sepia;
        if (theme == ReaderTheme.DARK) return R.id.chip_theme_dark;
        if (theme == ReaderTheme.NIGHT) return R.id.chip_theme_night;
        return R.id.chip_theme_light;
    }

    private void applyReaderConfig() {
        if (currentBookFile != null) ReaderSettingsStore.saveForFile(this, currentBookFile.getId(), currentConfig);
        if (readerEngine != null) readerEngine.applyConfig(currentConfig);
        updateModeButton();
    }

    private void toggleReadingMode() {
        if (currentBookFile != null && currentBookFile.getFileType() == BookFileType.PDF) {
            Toast.makeText(this, "PDF отображается постранично", Toast.LENGTH_SHORT).show();
            return;
        }
        currentConfig.setReadingMode(isPagedMode() ? ReadingMode.SCROLL : ReadingMode.PAGED);
        applyReaderConfig();
    }

    private boolean isPagedMode() {
        return currentBookFile != null && currentBookFile.getFileType() == BookFileType.PDF
                || currentConfig.getReadingMode() == ReadingMode.PAGED;
    }

    private void updateModeButton() {
        if (binding == null) return;
        binding.btnReaderMode.setText(currentBookFile != null && currentBookFile.getFileType() == BookFileType.PDF
                ? "Страницы PDF" : (currentConfig.getReadingMode() == ReadingMode.PAGED ? "Страницы" : "Прокрутка"));
    }

    private void updateProgressLabel(ReaderPosition position) {
        int percent = Math.max(0, Math.min(100, Math.round(position.getPercent())));
        String kind = currentBookFile != null && currentBookFile.getFileType() == BookFileType.PDF ? "Страница" : (isPagedMode() ? "Страница" : "Экран");
        int page = Math.max(1, position.getPageIndex() + 1);
        if (totalPages > 0) binding.tvReaderProgressText.setText(kind + " " + Math.min(page, totalPages) + " из " + totalPages + " · " + percent + "%");
        else binding.tvReaderProgressText.setText(kind + " " + page + " · вычисление · " + percent + "%");
    }

    private void syncPageSlider(ReaderPosition position) {
        if (binding == null || position == null) return;
        totalPages = readerEngine == null ? 0 : Math.max(0, readerEngine.getTotalPages());
        SeekBar slider = binding.seekbarReaderProgress;
        slider.setEnabled(totalPages > 0);
        if (totalPages <= 0) {
            slider.setMax(0);
            slider.setProgress(0);
            return;
        }
        slider.setMax(Math.max(0, totalPages - 1));
        slider.setProgress(Math.max(0, Math.min(totalPages - 1, position.getPageIndex())));
    }

    private void updateProgressPreview(int selectedPage) {
        int page = selectedPage + 1;
        int percent = totalPages > 1 ? Math.round(100f * selectedPage / (totalPages - 1)) : 100;
        String kind = currentBookFile != null && currentBookFile.getFileType() == BookFileType.PDF ? "Страница" : (isPagedMode() ? "Страница" : "Экран");
        binding.tvReaderProgressText.setText(totalPages > 0
                ? kind + " " + page + " из " + totalPages + " · " + percent + "%"
                : kind + " " + page + " · вычисление");
    }

    private void showTocBottomSheet() {
        if (readerEngine == null) return;
        List<TocItem> tocItems = readerEngine.getTableOfContents();

        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_toc, null);
        dialog.setContentView(view);

        TextView tvEmpty = view.findViewById(R.id.tv_toc_empty);
        androidx.recyclerview.widget.RecyclerView rvToc = view.findViewById(R.id.rv_toc);

        if (tocItems == null || tocItems.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvToc.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvToc.setVisibility(View.VISIBLE);
            rvToc.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));

            TocAdapter tocAdapter = new TocAdapter(item -> {
                readerEngine.seekToSection(item.getPageIndex());
                dialog.dismiss();
            });
            tocAdapter.setTocItems(tocItems);
            rvToc.setAdapter(tocAdapter);
        }

        dialog.show();
    }

    private void toggleControls() {
        isControlsVisible = !isControlsVisible;
        binding.readerToolbar.setVisibility(isControlsVisible && ReaderSettingsStore.showTopPanel(this) ? View.VISIBLE : View.GONE);
        binding.readerBottomBar.setVisibility(isControlsVisible && ReaderSettingsStore.showBottomPanel(this) ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (readerEngine != null && currentBookFile != null && ReaderSettingsStore.autoSaveProgress(this)) {
            saveCurrentProgress(currentBookFile.getId(), readerEngine.getCurrentPosition());
            progressHandler.removeCallbacks(persistProgressRunnable);
            persistPendingProgress();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (readerEngine != null) {
            if (currentBookFile != null && ReaderSettingsStore.autoSaveProgress(this)) {
                saveCurrentProgress(currentBookFile.getId(), readerEngine.getCurrentPosition());
                progressHandler.removeCallbacks(persistProgressRunnable);
                persistPendingProgress();
            }
            readerClosing = true;
            readerEngine.close();
        }
    }
}
