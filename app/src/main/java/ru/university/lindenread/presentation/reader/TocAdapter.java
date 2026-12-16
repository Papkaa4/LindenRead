package ru.university.lindenread.presentation.reader;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.university.lindenread.databinding.ItemTocBinding;
import ru.university.lindenread.domain.model.TocItem;

public class TocAdapter extends RecyclerView.Adapter<TocAdapter.ViewHolder> {

    public interface OnTocClickListener {
        void onTocClick(TocItem item);
    }

    private final OnTocClickListener listener;
    private List<TocItem> tocItems = new ArrayList<>();

    public TocAdapter(OnTocClickListener listener) {
        this.listener = listener;
    }

    public void setTocItems(List<TocItem> tocItems) {
        this.tocItems = tocItems != null ? tocItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTocBinding binding = ItemTocBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(tocItems.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return tocItems.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTocBinding binding;

        ViewHolder(ItemTocBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(TocItem item, OnTocClickListener listener) {
            binding.tvTocTitle.setText(item.getTitle());
            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onTocClick(item);
            });
        }
    }
}
