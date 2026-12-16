package ru.university.lindenread.presentation.library;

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
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import ru.university.lindenread.common.Constants;
import ru.university.lindenread.common.ReaderSettingsStore;
import ru.university.lindenread.data.storage.ImportManager;
import ru.university.lindenread.data.storage.StorageAccessManager;
import ru.university.lindenread.databinding.FragmentLibraryBinding;
import ru.university.lindenread.presentation.detail.BookDetailActivity;

public class LibraryFragment extends Fragment {

    private static final String TAG = "LindenRead_Library";
    private FragmentLibraryBinding binding;
    private LibraryViewModel viewModel;
    private BookAdapter adapter;
    private BookActionsViewModel actionsViewModel;
    private java.util.List<ru.university.lindenread.domain.model.Book> latestBooks = new java.util.ArrayList<>();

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
        binding = FragmentLibraryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(LibraryViewModel.class);
        actionsViewModel = new ViewModelProvider(this).get(BookActionsViewModel.class);

        boolean grid = ReaderSettingsStore.isGridLibrary(requireContext());
        adapter = new BookAdapter(grid, book -> {
            Log.d(TAG, "Book clicked in library: ID " + book.getId() + ", Title: " + book.getTitle());
            Intent intent = new Intent(requireContext(), BookDetailActivity.class);
            intent.putExtra(Constants.EXTRA_BOOK_ID, book.getId());
            startActivity(intent);
        });
        adapter.setOnBookActionListener((book, action) -> BookActionHandler.handle(this, book, action, actionsViewModel));

        binding.rvLibrary.setLayoutManager(grid ? new GridLayoutManager(requireContext(), 2) : new LinearLayoutManager(requireContext()));
        binding.rvLibrary.setAdapter(adapter);

        binding.fabImport.setOnClickListener(v -> openFilePicker());
        binding.btnEmptyAddBook.setOnClickListener(v -> openFilePicker());

        viewModel.getActiveBooks().observe(getViewLifecycleOwner(), books -> {
            Log.d(TAG, "Library LiveData update received. Books count: " + (books != null ? books.size() : 0));
            if (books != null && !books.isEmpty()) {
                latestBooks = new java.util.ArrayList<>(books);
                binding.layoutEmptyLibrary.setVisibility(View.GONE);
                binding.rvLibrary.setVisibility(View.VISIBLE);
                applySort();
            } else {
                latestBooks.clear();
                binding.layoutEmptyLibrary.setVisibility(View.VISIBLE);
                binding.rvLibrary.setVisibility(View.GONE);
                adapter.setBooks(null);
            }
        });
    }

    @Override public void onResume() {
        super.onResume();
        if (binding == null || adapter == null) return;
        boolean grid = ReaderSettingsStore.isGridLibrary(requireContext());
        adapter.setGridView(grid);
        binding.rvLibrary.setLayoutManager(grid ? new GridLayoutManager(requireContext(), 2) : new LinearLayoutManager(requireContext()));
        applySort();
    }

    private void applySort() {
        if (adapter == null) return;
        String order = ReaderSettingsStore.getLibrarySort(requireContext());
        java.util.List<ru.university.lindenread.domain.model.Book> sorted = new java.util.ArrayList<>(latestBooks);
        java.util.Comparator<ru.university.lindenread.domain.model.Book> byTitle = java.util.Comparator.comparing(b -> b.getTitle() == null ? "" : b.getTitle(), String.CASE_INSENSITIVE_ORDER);
        if ("title".equals(order)) sorted.sort(byTitle);
        else if ("author".equals(order)) sorted.sort(java.util.Comparator.comparing(b -> b.getAuthors() == null || b.getAuthors().isEmpty() || b.getAuthors().get(0).getName() == null ? "" : b.getAuthors().get(0).getName(), String.CASE_INSENSITIVE_ORDER));
        else if ("added".equals(order)) sorted.sort(java.util.Comparator.comparingLong(ru.university.lindenread.domain.model.Book::getCreatedAt).reversed());
        else sorted.sort(java.util.Comparator.comparingLong(ru.university.lindenread.domain.model.Book::getUpdatedAt).reversed());
        adapter.setBooks(sorted);
    }

    private void openFilePicker() {
        Log.d(TAG, "Opening system file picker ACTION_OPEN_DOCUMENT");
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        filePickerLauncher.launch(intent);
    }

    private void importSelectedFile(Uri uri) {
        Log.d(TAG, "Invoking ImportManager for URI: " + uri);
        Toast.makeText(requireContext(), "Импортирование файла...", Toast.LENGTH_SHORT).show();

        ImportManager.importUri(requireContext(), uri, false, new ImportManager.ImportCallback() {
            @Override
            public void onSuccess(long bookId, String title) {
                Log.d(TAG, "Import success! Book ID: " + bookId + ", Title: " + title);
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Книга \"" + title + "\" добавлена в библиотеку", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onDuplicateFound(long existingBookId, String title) {
                Log.d(TAG, "Import notice: Duplicate file found for book ID: " + existingBookId);
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Книга \"" + title + "\" уже есть в библиотеке", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Throwable throwable) {
                Log.e(TAG, "Import error: " + throwable.getMessage(), throwable);
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Ошибка импорта: " + throwable.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
