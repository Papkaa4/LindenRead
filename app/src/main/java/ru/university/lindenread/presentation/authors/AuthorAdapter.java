package ru.university.lindenread.presentation.authors;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.university.lindenread.databinding.ItemAuthorBinding;
import ru.university.lindenread.domain.model.Author;

public class AuthorAdapter extends RecyclerView.Adapter<AuthorAdapter.ViewHolder> {

    public interface OnAuthorClickListener {
        void onAuthorClick(Author author);
    }

    private final OnAuthorClickListener listener;
    private List<Author> authors = new ArrayList<>();

    public AuthorAdapter(OnAuthorClickListener listener) {
        this.listener = listener;
    }

    public void setAuthors(List<Author> authors) {
        this.authors = authors != null ? authors : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAuthorBinding binding = ItemAuthorBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(authors.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return authors.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAuthorBinding binding;

        ViewHolder(ItemAuthorBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Author author, OnAuthorClickListener listener) {
            binding.tvAuthorName.setText(author.getName());
            binding.tvBookCount.setText("Автор произведения");

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onAuthorClick(author);
            });
        }
    }
}
