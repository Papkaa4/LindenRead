package ru.university.lindenread.presentation.collections;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.university.lindenread.databinding.ItemCollectionBinding;
import ru.university.lindenread.domain.model.Collection;

public class CollectionAdapter extends RecyclerView.Adapter<CollectionAdapter.ViewHolder> {

    public interface OnCollectionClickListener {
        void onCollectionClick(Collection collection);
    }

    private final OnCollectionClickListener listener;
    private List<Collection> collections = new ArrayList<>();

    public CollectionAdapter(OnCollectionClickListener listener) {
        this.listener = listener;
    }

    public void setCollections(List<Collection> collections) {
        this.collections = collections != null ? collections : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCollectionBinding binding = ItemCollectionBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(collections.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return collections.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCollectionBinding binding;

        ViewHolder(ItemCollectionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Collection collection, OnCollectionClickListener listener) {
            binding.tvCollectionName.setText(collection.getName());
            binding.tvCollectionDescription.setText(collection.getDescription() != null ? collection.getDescription() : "Без описания");
            binding.tvBookCount.setText(collection.getBookCount() + " книг");

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onCollectionClick(collection);
            });
        }
    }
}
