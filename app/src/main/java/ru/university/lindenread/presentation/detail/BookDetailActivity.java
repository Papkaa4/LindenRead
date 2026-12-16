package ru.university.lindenread.presentation.detail;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import ru.university.lindenread.R;
import ru.university.lindenread.common.Constants;
import ru.university.lindenread.common.FileSizeFormatter;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.entity.ReadingProgressEntity;
import ru.university.lindenread.databinding.ActivityBookDetailBinding;
import ru.university.lindenread.domain.model.Author;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.presentation.reader.ReaderActivity;

public class BookDetailActivity extends AppCompatActivity {

    private ActivityBookDetailBinding binding;
    private BookDetailViewModel viewModel;
    private long bookId;
    private long selectedFileId = -1;
    private final List<LiveData<ReadingProgressEntity>> progressSources = new ArrayList<>();
    private final List<Observer<ReadingProgressEntity>> progressObservers = new ArrayList<>();
    private final List<MaterialCardView> fileCards = new ArrayList<>();
    private final List<Long> fileCardIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        bookId = getIntent().getLongExtra(Constants.EXTRA_BOOK_ID, -1);
        binding.btnReadNow.setEnabled(false);
        binding.toolbarDetail.setNavigationOnClickListener(v -> finish());
        viewModel = new ViewModelProvider(this).get(BookDetailViewModel.class);
        if (bookId != -1) viewModel.getBookById(bookId).observe(this, this::renderBook);
        binding.btnReadNow.setOnClickListener(v -> openReader(selectedFileId));
    }

    private void renderBook(Book book) {
        if (book == null || binding == null) return;
        binding.tvDetailTitle.setText(hasText(book.getTitle()) ? book.getTitle() : "Без названия");
        if (book.getAuthors() != null && !book.getAuthors().isEmpty()) {
            StringBuilder names = new StringBuilder();
            for (Author author : book.getAuthors()) {
                if (!hasText(author.getName())) continue;
                if (names.length() > 0) names.append("\n");
                names.append(author.getName().trim());
            }
            binding.tvDetailAuthor.setText(names.length() == 0 ? "Автор не указан" : names.toString());
        } else binding.tvDetailAuthor.setText("Автор не указан");

        if (hasText(book.getSeriesName())) {
            String series = "Серия: " + book.getSeriesName().trim();
            if (book.getSeriesNumber() > 0) series += " · №" + book.getSeriesNumber();
            binding.tvDetailSeries.setText(series);
            binding.tvDetailSeries.setVisibility(View.VISIBLE);
        } else binding.tvDetailSeries.setVisibility(View.GONE);

        if (hasText(book.getCoverPathOrUri())) Glide.with(this).load(book.getCoverPathOrUri())
                .placeholder(R.drawable.bg_cover_placeholder).error(R.drawable.bg_cover_placeholder).into(binding.ivDetailCover);
        else binding.ivDetailCover.setImageResource(R.drawable.bg_cover_placeholder);

        binding.tvDetailDescription.setText(hasText(book.getDescription()) ? book.getDescription().trim() : "Описание отсутствует");
        StringBuilder metadata = new StringBuilder();
        appendMetadata(metadata, "Жанр", book.getGenre());
        appendMetadata(metadata, "Язык", book.getLanguage());
        appendMetadata(metadata, "Издательство", book.getPublisher());
        if (book.getPublicationYear() > 0) appendMetadata(metadata, "Год", String.valueOf(book.getPublicationYear()));
        if (book.getStatus() != null) appendMetadata(metadata, "Статус", statusText(book.getStatus().name()));
        appendMetadata(metadata, "Добавлена", formatDate(book.getCreatedAt()));
        binding.tvDetailMetadata.setText(metadata.toString());

        renderFiles(book.getFiles());
    }

    private void renderFiles(List<BookFile> files) {
        clearProgressObservers();
        binding.layoutDetailFiles.removeAllViews();
        fileCards.clear();
        fileCardIds.clear();
        if (files == null || files.isEmpty()) {
            binding.tvDetailFormat.setText("Формат не определён · файл отсутствует");
            selectedFileId = -1;
            binding.btnReadNow.setEnabled(false);
            return;
        }
        if (selectedFileId < 0 || !containsFile(files, selectedFileId)) selectedFileId = files.get(0).getId();
        StringBuilder formats = new StringBuilder("Файлы: ");
        for (int i = 0; i < files.size(); i++) {
            if (i > 0) formats.append(", ");
            formats.append(files.get(i).getFileType() == null ? "Неизвестный" : files.get(i).getFileType().name());
        }
        binding.tvDetailFormat.setText(formats.toString());
        binding.btnReadNow.setEnabled(true);
        for (BookFile file : files) addFileRow(file);
        updateSelectedCards();
    }

    private void addFileRow(BookFile file) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(8);
        card.setLayoutParams(cardParams);
        card.setRadius(dp(12));
        card.setCardElevation(dp(1));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(0xFFDED5E6);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.addView(content);

        TextView title = textView(15, Color.BLACK, true);
        title.setText((file.getFileType() == null ? "Файл" : file.getFileType().name()) + " · " + FileSizeFormatter.format(file.getFileSize()));
        content.addView(title);

        TextView dates = textView(12, 0xFF655D69, false);
        dates.setText("Добавлен: " + formatDate(file.getDateAdded()) + "\nПоследнее чтение: " + formatDate(file.getLastOpenedAt()));
        content.addView(dates);

        TextView pageCount = textView(12, 0xFF655D69, false);
        if (file.getPageCount() > 0) pageCount.setText("Страниц: " + file.getPageCount());
        else pageCount.setText("Страниц: будет вычислено при чтении");
        content.addView(pageCount);

        ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-1, dp(6));
        progressParams.topMargin = dp(8);
        content.addView(progressBar, progressParams);
        TextView progressText = textView(12, 0xFF655D69, false);
        progressText.setGravity(Gravity.END);
        content.addView(progressText);
        Button readFile = new Button(this);
        readFile.setText("Читать этот файл");
        content.addView(readFile);

        View.OnClickListener select = v -> {
            selectedFileId = file.getId();
            updateSelectedCards();
        };
        card.setOnClickListener(select);
        readFile.setOnClickListener(v -> openReader(file.getId()));
        binding.layoutDetailFiles.addView(card);
        fileCards.add(card);
        fileCardIds.add(file.getId());

        LiveData<ReadingProgressEntity> source = AppDatabase.getInstance(this).progressDao().getProgressByFileId(file.getId());
        Observer<ReadingProgressEntity> observer = progress -> {
            int percent = progress == null ? 0 : Math.max(0, Math.min(100, Math.round(progress.percentCompleted)));
            progressBar.setProgress(percent);
            progressText.setText(progress == null ? "Прогресс: ещё не сохранён" : "Прочитано: " + percent + "%");
            if (file.getPageCount() == 0 && progress != null && progress.totalPagesOrChars > 0)
                pageCount.setText("Логических страниц на момент чтения: " + progress.totalPagesOrChars);
        };
        progressSources.add(source);
        progressObservers.add(observer);
        source.observe(this, observer);
    }

    private void updateSelectedCards() {
        for (int i = 0; i < fileCards.size(); i++) {
            boolean selected = fileCardIds.get(i) == selectedFileId;
            fileCards.get(i).setStrokeColor(selected ? 0xFF8D48A7 : 0xFFDED5E6);
            fileCards.get(i).setStrokeWidth(dp(selected ? 2 : 1));
        }
        binding.btnReadNow.setText("Читать выбранный файл");
    }

    private void openReader(long fileId) {
        if (fileId < 0) return;
        Intent intent = new Intent(this, ReaderActivity.class);
        intent.putExtra(Constants.EXTRA_BOOK_ID, bookId);
        intent.putExtra(Constants.EXTRA_FILE_ID, fileId);
        startActivity(intent);
    }

    private void clearProgressObservers() {
        for (int i = 0; i < progressSources.size(); i++) progressSources.get(i).removeObserver(progressObservers.get(i));
        progressSources.clear();
        progressObservers.clear();
    }

    private void appendMetadata(StringBuilder builder, String label, String value) {
        if (!hasText(value)) return;
        if (builder.length() > 0) builder.append('\n');
        builder.append(label).append(": ").append(value.trim());
    }

    private boolean containsFile(List<BookFile> files, long fileId) {
        for (BookFile file : files) if (file.getId() == fileId) return true;
        return false;
    }

    private String formatDate(Long millis) { return millis == null || millis <= 0 ? "не открывали" : DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(millis)); }
    private String formatDate(long millis) { return millis <= 0 ? "неизвестно" : DateFormat.getDateInstance(DateFormat.SHORT).format(new Date(millis)); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private TextView textView(int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }
    private boolean hasText(String value) { return value != null && !value.trim().isEmpty(); }
    private String statusText(String status) {
        switch (status) {
            case "READING": return "Читаю";
            case "COMPLETED": return "Прочитана";
            case "TO_READ": return "В планах";
            case "ON_HOLD": return "Отложена";
            default: return "Не начата";
        }
    }

    @Override protected void onDestroy() {
        clearProgressObservers();
        super.onDestroy();
    }
}
