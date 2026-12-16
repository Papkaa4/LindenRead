package ru.university.lindenread.presentation.trash;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

import ru.university.lindenread.databinding.ItemTrashBookBinding;
import ru.university.lindenread.domain.model.Book;

public class TrashAdapter extends RecyclerView.Adapter<TrashAdapter.ViewHolder> {

    public interface OnTrashActionListener {
        void onRestore(Book book);
        void onDeletePermanently(Book book);
    }

    private final OnTrashActionListener listener;
    private List<Book> books = new ArrayList<>();

    public TrashAdapter(OnTrashActionListener listener) {
        this.listener = listener;
    }

    public void setBooks(List<Book> books) {
        this.books = books != null ? books : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTrashBookBinding binding = ItemTrashBookBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(books.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemTrashBookBinding binding;

        ViewHolder(ItemTrashBookBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Book book, OnTrashActionListener listener) {
            binding.tvTitle.setText(book.getTitle());
            if (book.getAuthors() != null && !book.getAuthors().isEmpty()) {
                binding.tvAuthor.setText(book.getAuthors().get(0).getName());
            } else {
                binding.tvAuthor.setText("Неизвестный автор");
            }

            if (book.getCoverPathOrUri() != null) {
                Glide.with(itemView.getContext())
                        .load(book.getCoverPathOrUri())
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(binding.ivCover);
            } else {
                binding.ivCover.setImageResource(android.R.drawable.ic_menu_gallery);
            }

            binding.btnRestore.setOnClickListener(v -> {
                if (listener != null) listener.onRestore(book);
            });

            binding.btnDeletePermanently.setOnClickListener(v -> {
                if (listener != null) listener.onDeletePermanently(book);
            });
        }
    }
}
