package ru.university.lindenread.presentation.library;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import ru.university.lindenread.R;
import ru.university.lindenread.common.Constants;
import ru.university.lindenread.common.ReaderSettingsStore;
import ru.university.lindenread.databinding.FragmentLibraryBinding;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.presentation.detail.BookDetailActivity;

/** Displays completed books; changing a book's status removes it from this live section. */
public class ReadBooksFragment extends Fragment {
    private FragmentLibraryBinding binding;
    private BookAdapter adapter;
    private BookActionsViewModel viewModel;
    private List<Book> sourceBooks = new ArrayList<>();
    private String query = "";
    private int sortMode;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        binding = FragmentLibraryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        viewModel = new ViewModelProvider(this).get(BookActionsViewModel.class);
        adapter = new BookAdapter(false, book -> {
            Intent intent = new Intent(requireContext(), BookDetailActivity.class);
            intent.putExtra(Constants.EXTRA_BOOK_ID, book.getId());
            startActivity(intent);
        });
        adapter.setOnBookActionListener((book, action) -> BookActionHandler.handle(this, book, action, viewModel));
        binding.rvLibrary.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLibrary.setAdapter(adapter);
        binding.fabImport.setVisibility(View.GONE);
        binding.btnEmptyAddBook.setVisibility(View.GONE);
        binding.readBooksFilters.setVisibility(View.VISIBLE);
        binding.tvEmptyLibraryTitle.setText("Прочитанных книг пока нет");

        ArrayAdapter<CharSequence> sortAdapter = ArrayAdapter.createFromResource(requireContext(),
                R.array.read_books_sort_options, android.R.layout.simple_spinner_item);
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.readBooksSort.setAdapter(sortAdapter);
        // Map the existing persisted library sort key to this section's display labels.
        String savedSort = ReaderSettingsStore.getLibrarySort(requireContext());
        if ("title".equals(savedSort)) sortMode = 1;
        else if ("author".equals(savedSort)) sortMode = 2;
        else if ("added".equals(savedSort)) sortMode = 3;
        binding.readBooksSort.setSelection(sortMode);
        binding.readBooksSort.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View child, int position, long id) {
                sortMode = position;
                renderBooks();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        binding.readBooksSearch.setOnQueryTextListener(new androidx.appcompat.widget.SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String text) {
                query = text == null ? "" : text;
                adapter.setFilterQuery(query);
                updateEmptyState();
                return true;
            }
            @Override public boolean onQueryTextChange(String text) {
                query = text == null ? "" : text;
                adapter.setFilterQuery(query);
                updateEmptyState();
                return true;
            }
        });

        viewModel.getCompletedBooks().observe(getViewLifecycleOwner(), books -> {
            sourceBooks = books == null ? new ArrayList<>() : new ArrayList<>(books);
            renderBooks();
            updateEmptyState();
        });
    }

    private void updateEmptyState() {
        if (binding == null || adapter == null) return;
        boolean empty = adapter.getItemCount() == 0;
        binding.layoutEmptyLibrary.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvLibrary.setVisibility(sourceBooks.isEmpty() ? View.GONE : View.VISIBLE);
        binding.tvEmptyLibraryTitle.setText(sourceBooks.isEmpty() ? "Прочитанных книг пока нет" : "Ничего не найдено");
    }

    private void renderBooks() {
        if (adapter == null) return;
        List<Book> sorted = new ArrayList<>(sourceBooks);
        if (sortMode == 1) sorted.sort(Comparator.comparing(b -> text(b.getTitle()), String.CASE_INSENSITIVE_ORDER));
        else if (sortMode == 2) sorted.sort(Comparator.comparing(b -> firstAuthor(b), String.CASE_INSENSITIVE_ORDER));
        else if (sortMode == 3) sorted.sort(Comparator.comparingLong(Book::getCreatedAt).reversed());
        else sorted.sort(Comparator.comparingLong(Book::getUpdatedAt).reversed());
        adapter.setBooks(sorted);
        adapter.setFilterQuery(query);
    }

    private static String firstAuthor(Book book) {
        return book.getAuthors() == null || book.getAuthors().isEmpty() ? "" : text(book.getAuthors().get(0).getName());
    }

    private static String text(String value) { return value == null ? "" : value; }

    @Override public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        adapter = null;
    }
}
