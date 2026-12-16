package ru.university.lindenread.presentation.formats;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.Map;

import ru.university.lindenread.databinding.FragmentFormatsBinding;
import ru.university.lindenread.domain.model.BookFileType;
import ru.university.lindenread.presentation.main.MainActivity;

public class FormatsFragment extends Fragment {

    private FragmentFormatsBinding binding;
    private FormatsViewModel viewModel;
    private FormatAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentFormatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(FormatsViewModel.class);

        adapter = new FormatAdapter(fileType -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToLibraryWithFilter(fileType.name());
            }
        });

        binding.rvFormats.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFormats.setAdapter(adapter);

        viewModel.getActiveBooks().observe(getViewLifecycleOwner(), books -> {
            Map<BookFileType, Integer> counts = viewModel.calculateFormatCounts(books);
            adapter.setFormatCounts(counts);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
