package ru.university.lindenread.presentation.formats;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.university.lindenread.databinding.ItemFormatBinding;
import ru.university.lindenread.domain.model.BookFileType;

public class FormatAdapter extends RecyclerView.Adapter<FormatAdapter.ViewHolder> {

    public interface OnFormatClickListener {
        void onFormatClick(BookFileType fileType);
    }

    private final OnFormatClickListener listener;
    private final List<BookFileType> formats = new ArrayList<>(Arrays.asList(BookFileType.values()));
    private Map<BookFileType, Integer> formatCounts = new HashMap<>();

    public FormatAdapter(OnFormatClickListener listener) {
        this.listener = listener;
    }

    public void setFormatCounts(Map<BookFileType, Integer> counts) {
        this.formatCounts = counts != null ? counts : new HashMap<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFormatBinding binding = ItemFormatBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BookFileType type = formats.get(position);
        int count = formatCounts.containsKey(type) ? formatCounts.get(type) : 0;
        holder.bind(type, count, listener);
    }

    @Override
    public int getItemCount() {
        return formats.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemFormatBinding binding;

        ViewHolder(ItemFormatBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(BookFileType fileType, int count, OnFormatClickListener listener) {
            binding.tvFormatBadge.setText(fileType.name());
            binding.tvFormatName.setText("Формат " + fileType.name());
            binding.tvFormatInfo.setText(count + " файлов в локальной библиотеке");

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onFormatClick(fileType);
            });
        }
    }
}
