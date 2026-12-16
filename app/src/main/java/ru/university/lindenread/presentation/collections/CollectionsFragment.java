package ru.university.lindenread.presentation.collections;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import ru.university.lindenread.R;
import ru.university.lindenread.databinding.FragmentCollectionsBinding;

public class CollectionsFragment extends Fragment {

    private FragmentCollectionsBinding binding;
    private CollectionsViewModel viewModel;
    private CollectionAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCollectionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(CollectionsViewModel.class);

        adapter = new CollectionAdapter(collection -> {
            Intent intent = new Intent(requireContext(), CollectionDetailActivity.class);
            intent.putExtra("extra_collection_id", collection.getId());
            startActivity(intent);
        });

        binding.rvCollections.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCollections.setAdapter(adapter);

        binding.fabCreateCollection.setOnClickListener(v -> showCreateCollectionDialog());

        viewModel.getCollections().observe(getViewLifecycleOwner(), collections -> {
            if (collections != null) {
                adapter.setCollections(collections);
            }
        });
    }

    private void showCreateCollectionDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_create_collection, null);
        EditText etName = dialogView.findViewById(R.id.et_collection_name);
        EditText etDesc = dialogView.findViewById(R.id.et_collection_desc);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setPositiveButton("Создать", (ignoredDialog, which) -> {
                    String name = etName.getText() != null ? etName.getText().toString().trim() : "";
                    String desc = etDesc.getText() != null ? etDesc.getText().toString().trim() : "";
                    if (!name.isEmpty()) {
                        viewModel.createCollection(name, desc);
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
        ru.university.lindenread.presentation.library.LindenDialogStyler.style(dialog, requireContext());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
