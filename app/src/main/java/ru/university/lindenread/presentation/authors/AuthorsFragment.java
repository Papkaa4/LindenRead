package ru.university.lindenread.presentation.authors;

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

import ru.university.lindenread.databinding.FragmentAuthorsBinding;

public class AuthorsFragment extends Fragment {

    private FragmentAuthorsBinding binding;
    private AuthorsViewModel viewModel;
    private AuthorAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAuthorsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthorsViewModel.class);

        adapter = new AuthorAdapter(author -> {
            Intent intent = new Intent(requireContext(), AuthorDetailActivity.class);
            intent.putExtra("extra_author_id", author.getId());
            startActivity(intent);
        });

        binding.rvAuthors.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAuthors.setAdapter(adapter);

        viewModel.getAuthors().observe(getViewLifecycleOwner(), authors -> {
            if (authors != null) {
                adapter.setAuthors(authors);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
