package ru.university.lindenread.presentation.library;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import ru.university.lindenread.R;
import ru.university.lindenread.common.AppExecutors;
import ru.university.lindenread.common.FileSizeFormatter;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.entity.ReadingProgressEntity;
import ru.university.lindenread.databinding.ItemBookGridBinding;
import ru.university.lindenread.databinding.ItemBookListBinding;
import ru.university.lindenread.domain.model.Book;

public class BookAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnBookClickListener {
        void onBookClick(Book book);
    }
    public interface OnBookActionListener { void onBookAction(Book book, String action); }

    private boolean isGridView;
    private final OnBookClickListener clickListener;
    private OnBookActionListener actionListener;
    private long collectionIdForRemoval = -1;
    private android.content.Context context;
    private List<Book> books = new ArrayList<>();
    private List<Book> sourceBooks = new ArrayList<>();
    private String filterQuery = "";
    private final Map<Long, Integer> progressByFileId = new HashMap<>();
    private int progressLoadGeneration;

    public BookAdapter(boolean isGridView, OnBookClickListener clickListener) {
        this.isGridView = isGridView;
        this.clickListener = clickListener;
    }

    public void setBooks(List<Book> books) {
        this.sourceBooks = books != null ? new ArrayList<>(books) : new ArrayList<>();
        applyFilter();
        loadProgressBatch();
        notifyDataSetChanged();
    }

    public void setFilterQuery(String query) {
        filterQuery = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        applyFilter();
        notifyDataSetChanged();
    }

    private void applyFilter() {
        if (filterQuery.isEmpty()) {
            books = new ArrayList<>(sourceBooks);
            return;
        }
        List<Book> filtered = new ArrayList<>();
        for (Book book : sourceBooks) {
            if (matchesFilter(book, filterQuery)) filtered.add(book);
        }
        books = filtered;
    }

    private boolean matchesFilter(Book book, String query) {
        if (contains(book.getTitle(), query) || contains(book.getSeriesName(), query)) return true;
        if (book.getAuthors() != null) for (ru.university.lindenread.domain.model.Author author : book.getAuthors()) {
            if (author != null && contains(author.getName(), query)) return true;
        }
        return false;
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(java.util.Locale.ROOT).contains(query);
    }

    public void setGridView(boolean gridView) { if (isGridView != gridView) { isGridView = gridView; notifyDataSetChanged(); } }
    public boolean isGridView() { return isGridView; }
    public void setOnBookActionListener(OnBookActionListener listener) { actionListener = listener; }
    public void setCollectionIdForRemoval(long collectionId) { collectionIdForRemoval = collectionId; }

    @Override public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        context = recyclerView.getContext().getApplicationContext();
    }

    public void refreshProgress() {
        progressByFileId.clear();
        loadProgressBatch();
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return isGridView ? 1 : 0;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == 1) {
            ItemBookGridBinding binding = ItemBookGridBinding.inflate(inflater, parent, false);
            return new GridViewHolder(binding);
        } else {
            ItemBookListBinding binding = ItemBookListBinding.inflate(inflater, parent, false);
            return new ListViewHolder(binding);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Book book = books.get(position);
        attachActions(holder, book);
        if (holder instanceof GridViewHolder) {
            GridViewHolder gridHolder = (GridViewHolder) holder;
            gridHolder.bind(book, clickListener);
            bindProgress(gridHolder, book);
        } else if (holder instanceof ListViewHolder) {
            ListViewHolder listHolder = (ListViewHolder) holder;
            listHolder.bind(book, clickListener);
            bindProgress(listHolder, book);
        }
    }

    private void attachActions(RecyclerView.ViewHolder holder, Book book) {
        holder.itemView.setOnLongClickListener(v -> {
            if (actionListener == null) return false;
            PopupMenu menu = new PopupMenu(v.getContext(), v);
            menu.getMenu().add(0, 1, 0, book.isFavorite() ? "Убрать из избранного" : "В избранное");
            menu.getMenu().add(0, 2, 1, "Добавить в коллекцию");
            android.view.SubMenu status = menu.getMenu().addSubMenu("Статус чтения");
            status.add(0, 30, 0, "Читаю сейчас");
            status.add(0, 31, 1, "Отложено");
            status.add(0, 32, 2, "Буду читать");
            status.add(0, 33, 3, "Прочитано");
            menu.getMenu().add(0, 4, 3, "Переместить в корзину");
            if (collectionIdForRemoval >= 0) menu.getMenu().add(0, 5, 4, "Удалить из этой коллекции");
            menu.setOnMenuItemClickListener(item -> {
                String action;
                switch (item.getItemId()) {
                    case 1: action = "favorite"; break;
                    case 2: action = "collection"; break;
                    case 30: action = "status:READING"; break;
                    case 31: action = "status:ON_HOLD"; break;
                    case 32: action = "status:TO_READ"; break;
                    case 33: action = "status:COMPLETED"; break;
                    case 4: action = "trash"; break;
                    case 5: action = "remove-collection:" + collectionIdForRemoval; break;
                    default: return false;
                }
                actionListener.onBookAction(book, action);
                return true;
            });
            menu.show();
            return true;
        });
    }

    private void bindProgress(RecyclerView.ViewHolder holder, Book book) {
        ru.university.lindenread.domain.model.BookFile progressFile = getProgressFile(book);
        if (progressFile == null) {
            showProgress(holder, null);
            return;
        }
        long fileId = progressFile.getId();
        Integer cached = progressByFileId.get(fileId);
        if (cached != null) showProgress(holder, cached >= 0 ? cached : null);
        else showProgressLoading(holder);
    }

    private void loadProgressBatch() {
        final int generation = ++progressLoadGeneration;
        final List<Long> fileIds = new ArrayList<>();
        for (Book book : sourceBooks) {
            ru.university.lindenread.domain.model.BookFile file = getProgressFile(book);
            if (file != null && !progressByFileId.containsKey(file.getId()) && !fileIds.contains(file.getId())) fileIds.add(file.getId());
        }
        if (fileIds.isEmpty()) return;
        final android.content.Context context = holderContext();
        if (context == null) return;
        AppExecutors.getInstance().diskIO().execute(() -> {
            Map<Long, Integer> loaded = new HashMap<>();
            try {
                for (int start = 0; start < fileIds.size(); start += 900) {
                    List<Long> batch = fileIds.subList(start, Math.min(fileIds.size(), start + 900));
                    for (ReadingProgressEntity progress : AppDatabase.getInstance(context).progressDao().getProgressForFileIdsSync(batch))
                        loaded.put(progress.fileId, Math.max(0, Math.min(100, Math.round(progress.percentCompleted))));
                }
            } catch (Exception ignored) { }
            for (Long id : fileIds) if (!loaded.containsKey(id)) loaded.put(id, -1);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (generation != progressLoadGeneration) return;
                progressByFileId.putAll(loaded);
                notifyDataSetChanged();
            });
        });
    }

    private android.content.Context holderContext() {
        return context;
    }

    private ru.university.lindenread.domain.model.BookFile getProgressFile(Book book) {
        if (book.getFiles() == null || book.getFiles().isEmpty()) return null;
        ru.university.lindenread.domain.model.BookFile latest = book.getFiles().get(0);
        long latestAt = latest.getLastOpenedAt() == null ? 0L : latest.getLastOpenedAt();
        for (ru.university.lindenread.domain.model.BookFile file : book.getFiles()) {
            long openedAt = file.getLastOpenedAt() == null ? 0L : file.getLastOpenedAt();
            if (openedAt > latestAt) { latest = file; latestAt = openedAt; }
        }
        return latest;
    }

    private void showProgress(RecyclerView.ViewHolder holder, Integer percent) {
        if (!ru.university.lindenread.common.ReaderSettingsStore.showCardProgress(holder.itemView.getContext())) percent = null;
        if (holder instanceof ListViewHolder) ((ListViewHolder) holder).showProgress(percent);
        else if (holder instanceof GridViewHolder) ((GridViewHolder) holder).showProgress(percent);
    }

    private void showProgressLoading(RecyclerView.ViewHolder holder) {
        if (holder instanceof ListViewHolder) ((ListViewHolder) holder).showProgressLoading();
        else if (holder instanceof GridViewHolder) ((GridViewHolder) holder).showProgressLoading();
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    static class GridViewHolder extends RecyclerView.ViewHolder {
        private final ItemBookGridBinding binding;

        GridViewHolder(ItemBookGridBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Book book, OnBookClickListener listener) {
            binding.tvTitle.setText((book.isFavorite() ? "★ " : "") + (book.getTitle() != null ? book.getTitle() : "Без названия"));
            if (book.getAuthors() != null && !book.getAuthors().isEmpty()) {
                binding.tvAuthor.setText(book.getAuthors().get(0).getName() + statusSuffix(book));
            } else {
                binding.tvAuthor.setText("Неизвестный автор" + statusSuffix(book));
            }

            if (book.getSeriesName() != null && !book.getSeriesName().trim().isEmpty()) {
                binding.tvSeries.setVisibility(View.VISIBLE);
                binding.tvSeries.setText(book.getSeriesName() + (book.getSeriesNumber() > 0 ? " · №" + book.getSeriesNumber() : ""));
            } else binding.tvSeries.setVisibility(View.GONE);

            if (book.getFiles() != null && !book.getFiles().isEmpty()) {
                binding.tvFormatBadge.setText(book.getFiles().get(0).getFileType().name());
                binding.tvFormatBadge.setVisibility(View.VISIBLE);
            } else {
                binding.tvFormatBadge.setVisibility(View.GONE);
            }

            if (book.getCoverPathOrUri() != null && !book.getCoverPathOrUri().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(book.getCoverPathOrUri())
                        .placeholder(R.drawable.bg_cover_placeholder)
                        .error(R.drawable.bg_cover_placeholder)
                        .into(binding.ivCover);
            } else {
                binding.ivCover.setImageResource(R.drawable.bg_cover_placeholder);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onBookClick(book);
            });
        }

        void showProgressLoading() {
            binding.gridProgressContainer.setVisibility(View.VISIBLE);
            binding.pbGridProgress.setProgress(0);
            binding.tvGridProgress.setText("…");
        }

        void showProgress(Integer percent) {
            if (percent == null) { binding.gridProgressContainer.setVisibility(View.GONE); return; }
            binding.gridProgressContainer.setVisibility(View.VISIBLE);
            binding.pbGridProgress.setProgress(percent);
            binding.tvGridProgress.setText(percent + "%");
        }
    }

    static class ListViewHolder extends RecyclerView.ViewHolder {
        private final ItemBookListBinding binding;

        ListViewHolder(ItemBookListBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Book book, OnBookClickListener listener) {
            binding.tvTitle.setText((book.isFavorite() ? "★ " : "") + (book.getTitle() != null ? book.getTitle() : "Без названия"));
            if (book.getAuthors() != null && !book.getAuthors().isEmpty()) {
                binding.tvAuthor.setText(book.getAuthors().get(0).getName() + statusSuffix(book));
            } else {
                binding.tvAuthor.setText("Неизвестный автор" + statusSuffix(book));
            }

            if (book.getSeriesName() != null && !book.getSeriesName().trim().isEmpty()) {
                binding.tvSeries.setVisibility(View.VISIBLE);
                binding.tvSeries.setText(book.getSeriesName() + (book.getSeriesNumber() > 0 ? " · №" + book.getSeriesNumber() : ""));
            } else binding.tvSeries.setVisibility(View.GONE);

            if (book.getFiles() != null && !book.getFiles().isEmpty()) {
                ru.university.lindenread.domain.model.BookFile file = book.getFiles().get(0);
                binding.tvInfo.setText((file.getFileType() == null ? "Формат неизвестен" : file.getFileType().name())
                        + " · " + FileSizeFormatter.format(file.getFileSize()));
            } else {
                binding.tvInfo.setText("Формат неизвестен");
            }

            if (book.getCoverPathOrUri() != null && !book.getCoverPathOrUri().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(book.getCoverPathOrUri())
                        .placeholder(R.drawable.bg_cover_placeholder)
                        .error(R.drawable.bg_cover_placeholder)
                        .into(binding.ivCover);
            } else {
                binding.ivCover.setImageResource(R.drawable.bg_cover_placeholder);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onBookClick(book);
            });
        }

        void showProgressLoading() {
            binding.bookProgressContainer.setVisibility(View.VISIBLE);
            binding.pbBookProgress.setProgress(0);
            binding.tvBookProgress.setText("…");
        }

        void showProgress(Integer percent) {
            if (percent == null) {
                binding.bookProgressContainer.setVisibility(View.GONE);
                return;
            }
            binding.bookProgressContainer.setVisibility(View.VISIBLE);
            binding.pbBookProgress.setProgress(percent);
            binding.tvBookProgress.setText(percent + "%");
        }
    }

    private static String statusSuffix(Book book) {
        if (book.getStatus() == null) return "";
        switch (book.getStatus()) {
            case READING: return " · Читаю";
            case ON_HOLD: return " · Отложено";
            case TO_READ: return " · В планах";
            case COMPLETED: return " · Прочитано";
            default: return "";
        }
    }
}
