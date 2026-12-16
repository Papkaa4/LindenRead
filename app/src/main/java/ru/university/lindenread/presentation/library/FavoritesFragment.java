package ru.university.lindenread.presentation.library;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import ru.university.lindenread.R;
import ru.university.lindenread.common.Constants;
import ru.university.lindenread.databinding.FragmentLibraryBinding;
import ru.university.lindenread.presentation.detail.BookDetailActivity;

public class FavoritesFragment extends Fragment {
    private FragmentLibraryBinding binding;
    private BookAdapter adapter;
    private BookActionsViewModel viewModel;
    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        binding = FragmentLibraryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        viewModel = new ViewModelProvider(this).get(BookActionsViewModel.class);
        adapter = new BookAdapter(false, book -> { Intent intent = new Intent(requireContext(), BookDetailActivity.class); intent.putExtra(Constants.EXTRA_BOOK_ID, book.getId()); startActivity(intent); });
        adapter.setOnBookActionListener((book, action) -> BookActionHandler.handle(this, book, action, viewModel));
        binding.rvLibrary.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvLibrary.setAdapter(adapter);
        binding.fabImport.setVisibility(View.GONE);
        binding.btnEmptyAddBook.setVisibility(View.GONE);
        binding.tvEmptyLibraryTitle.setText("В избранном пока нет книг");
        viewModel.getFavoriteBooks().observe(getViewLifecycleOwner(), books -> {
            boolean empty = books == null || books.isEmpty();
            binding.layoutEmptyLibrary.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.rvLibrary.setVisibility(empty ? View.GONE : View.VISIBLE);
            adapter.setBooks(books);
        });
    }
    @Override public void onDestroyView() { super.onDestroyView(); binding = null; }
}
