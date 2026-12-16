package ru.university.lindenread.presentation.trash;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import ru.university.lindenread.databinding.FragmentTrashBinding;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.data.repository.BookRepositoryImpl;

public class TrashFragment extends Fragment {

    private FragmentTrashBinding binding;
    private TrashViewModel viewModel;
    private TrashAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTrashBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TrashViewModel.class);

        adapter = new TrashAdapter(new TrashAdapter.OnTrashActionListener() {
            @Override
            public void onRestore(Book book) {
                viewModel.restoreBook(book.getId(), success -> Toast.makeText(requireContext(), success ? "Книга восстановлена" : "Не удалось восстановить книгу", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onDeletePermanently(Book book) {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Окончательное удаление")
                        .setMessage("Вы действительно хотите удалить книгу \"" + book.getTitle() + "\"?")
                        .setPositiveButton("Удалить", (dialog, which) -> {
                            viewModel.deletePermanently(book.getId(), success -> Toast.makeText(requireContext(), success ? "Книга удалена из базы" : "Не удалось удалить книгу", Toast.LENGTH_SHORT).show());
                        })
                        .setNegativeButton("Отмена", null)
                        .show();
            }
        });

        binding.rvTrash.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTrash.setAdapter(adapter);

        viewModel.getDeletedBooks().observe(getViewLifecycleOwner(), books -> {
            if (books != null) {
                adapter.setBooks(books);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
