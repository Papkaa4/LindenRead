package ru.university.lindenread.presentation.home;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;

import ru.university.lindenread.R;
import ru.university.lindenread.common.Constants;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.entity.ReadingProgressEntity;
import ru.university.lindenread.data.storage.ImportManager;
import ru.university.lindenread.data.storage.StorageAccessManager;
import ru.university.lindenread.databinding.FragmentHomeBinding;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.presentation.detail.BookDetailActivity;
import ru.university.lindenread.presentation.library.BookAdapter;
import ru.university.lindenread.presentation.reader.ReaderActivity;

public class HomeFragment extends Fragment {

    private static final String TAG = "LindenRead_Home";
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private BookAdapter adapter;
    private ru.university.lindenread.presentation.library.BookActionsViewModel actionsViewModel;
    private LiveData<ReadingProgressEntity> continueProgressLiveData;
    private Observer<ReadingProgressEntity> continueProgressObserver;

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    Log.d(TAG, "File picker returned result URI: " + uri);
                    if (uri != null) {
                        StorageAccessManager.takePersistableUriPermission(requireContext(), uri, result.getData());
                        importSelectedFile(uri);
                    }
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        actionsViewModel = new ViewModelProvider(this).get(ru.university.lindenread.presentation.library.BookActionsViewModel.class);

        adapter = new BookAdapter(false, book -> {
            Intent intent = new Intent(requireContext(), BookDetailActivity.class);
            intent.putExtra(Constants.EXTRA_BOOK_ID, book.getId());
            startActivity(intent);
        });
        adapter.setOnBookActionListener((book, action) -> ru.university.lindenread.presentation.library.BookActionHandler.handle(this, book, action, actionsViewModel));

        binding.rvHomeBooks.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHomeBooks.setAdapter(adapter);

        binding.btnHomeAddBook.setOnClickListener(v -> openFilePicker());
        binding.cardHomeImport.setOnClickListener(v -> openFilePicker());

        viewModel.getActiveBooks().observe(getViewLifecycleOwner(), books -> {
            if (books != null && !books.isEmpty()) {
                Book continueBook = books.get(0);
                binding.cardContinueReading.setVisibility(View.VISIBLE);
                java.util.List<Book> homeBooks = new java.util.ArrayList<>(books);
                String order = ru.university.lindenread.common.ReaderSettingsStore.getLibrarySort(requireContext());
                if ("title".equals(order)) homeBooks.sort(java.util.Comparator.comparing(b -> b.getTitle() == null ? "" : b.getTitle(), String.CASE_INSENSITIVE_ORDER));
                else if ("author".equals(order)) homeBooks.sort(java.util.Comparator.comparing(b -> b.getAuthors() == null || b.getAuthors().isEmpty() || b.getAuthors().get(0).getName() == null ? "" : b.getAuthors().get(0).getName(), String.CASE_INSENSITIVE_ORDER));
                else if ("added".equals(order)) homeBooks.sort(java.util.Comparator.comparingLong(Book::getCreatedAt).reversed());
                else homeBooks.sort(java.util.Comparator.comparingLong(Book::getUpdatedAt).reversed());
                adapter.setBooks(homeBooks);
                binding.tvContinueTitle.setText(continueBook.getTitle());

                if (continueBook.getAuthors() != null && !continueBook.getAuthors().isEmpty()) {
                    binding.tvContinueAuthor.setText(continueBook.getAuthors().get(0).getName());
                } else {
                    binding.tvContinueAuthor.setText("Неизвестный автор");
                }
                if (continueBook.getSeriesName() != null && !continueBook.getSeriesName().trim().isEmpty()) {
                    binding.tvContinueSeries.setVisibility(View.VISIBLE);
                    binding.tvContinueSeries.setText(continueBook.getSeriesName()
                            + (continueBook.getSeriesNumber() > 0 ? " · №" + continueBook.getSeriesNumber() : ""));
                } else binding.tvContinueSeries.setVisibility(View.GONE);

                if (continueBook.getCoverPathOrUri() != null && !continueBook.getCoverPathOrUri().isEmpty()) {
                    Glide.with(this)
                            .load(continueBook.getCoverPathOrUri())
                            .placeholder(R.drawable.bg_cover_placeholder)
                            .error(R.drawable.bg_cover_placeholder)
                            .into(binding.ivContinueCover);
                } else {
                    binding.ivContinueCover.setImageResource(R.drawable.bg_cover_placeholder);
                }

                observeContinueProgress(continueBook);

                binding.cardContinueReading.setOnClickListener(v -> {
                    Intent intent = new Intent(requireContext(), ReaderActivity.class);
                    intent.putExtra(Constants.EXTRA_BOOK_ID, continueBook.getId());
                    ru.university.lindenread.domain.model.BookFile recentFile = mostRecentlyOpenedFile(continueBook);
                    if (recentFile != null) intent.putExtra(Constants.EXTRA_FILE_ID, recentFile.getId());
                    startActivity(intent);
                });
            } else {
                binding.cardContinueReading.setVisibility(View.GONE);
                adapter.setBooks(null);
            }
        });
    }

    private ru.university.lindenread.domain.model.BookFile mostRecentlyOpenedFile(Book book) {
        if (book.getFiles() == null || book.getFiles().isEmpty()) return null;
        ru.university.lindenread.domain.model.BookFile recent = book.getFiles().get(0);
        long lastOpened = recent.getLastOpenedAt() == null ? 0L : recent.getLastOpenedAt();
        for (ru.university.lindenread.domain.model.BookFile file : book.getFiles()) {
            long candidate = file.getLastOpenedAt() == null ? 0L : file.getLastOpenedAt();
            if (candidate > lastOpened) { recent = file; lastOpened = candidate; }
        }
        return recent;
    }

    private void observeContinueProgress(Book book) {
        if (continueProgressLiveData != null && continueProgressObserver != null) {
            continueProgressLiveData.removeObserver(continueProgressObserver);
        }
        if (book.getFiles() == null || book.getFiles().isEmpty()) {
            binding.pbContinueProgress.setProgress(0);
            binding.tvContinuePercent.setText("0% прочитано");
            continueProgressLiveData = null;
            continueProgressObserver = null;
            return;
        }
        ru.university.lindenread.domain.model.BookFile recentFile = mostRecentlyOpenedFile(book);
        if (recentFile == null) return;
        long fileId = recentFile.getId();
        continueProgressLiveData = AppDatabase.getInstance(requireContext()).progressDao().getProgressByFileId(fileId);
        continueProgressObserver = progress -> {
            int percent = progress == null ? 0 : Math.max(0, Math.min(100, Math.round(progress.percentCompleted)));
            if (binding != null) {
                binding.pbContinueProgress.setProgress(percent);
                binding.tvContinuePercent.setText(percent + "% прочитано");
            }
        };
        continueProgressLiveData.observe(getViewLifecycleOwner(), continueProgressObserver);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) adapter.refreshProgress();
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        filePickerLauncher.launch(intent);
    }

    private void importSelectedFile(Uri uri) {
        Toast.makeText(requireContext(), "Импортирование файла...", Toast.LENGTH_SHORT).show();
        ImportManager.importUri(requireContext(), uri, false, new ImportManager.ImportCallback() {
            @Override
            public void onSuccess(long bookId, String title) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Книга \"" + title + "\" добавлена в библиотеку", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onDuplicateFound(long existingBookId, String title) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Книга \"" + title + "\" уже есть в библиотеке", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Throwable throwable) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Ошибка импорта: " + throwable.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        if (continueProgressLiveData != null && continueProgressObserver != null) {
            continueProgressLiveData.removeObserver(continueProgressObserver);
        }
        continueProgressLiveData = null;
        continueProgressObserver = null;
        super.onDestroyView();
        binding = null;
    }
}
