package ru.university.lindenread.presentation.collections;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import ru.university.lindenread.databinding.ActivityCollectionDetailBinding;
import ru.university.lindenread.presentation.library.BookActionsViewModel;
import ru.university.lindenread.presentation.library.BookAdapter;
import ru.university.lindenread.presentation.detail.BookDetailActivity;
import ru.university.lindenread.common.Constants;
import android.content.Intent;
import android.widget.Toast;

public class CollectionDetailActivity extends AppCompatActivity {

    private ActivityCollectionDetailBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCollectionDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarCollection.setNavigationOnClickListener(v -> finish());
        long collectionId = getIntent().getLongExtra("extra_collection_id", -1);
        BookActionsViewModel viewModel = new ViewModelProvider(this).get(BookActionsViewModel.class);
        BookAdapter adapter = new BookAdapter(false, book -> {
            Intent intent = new Intent(this, BookDetailActivity.class);
            intent.putExtra(Constants.EXTRA_BOOK_ID, book.getId());
            startActivity(intent);
        });
        adapter.setCollectionIdForRemoval(collectionId);
        adapter.setOnBookActionListener((book, action) -> {
            if (action.startsWith("remove-collection:")) {
                viewModel.removeFromCollection(book.getId(), collectionId, success -> Toast.makeText(this,
                        success ? "Книга удалена из коллекции" : "Не удалось удалить книгу", Toast.LENGTH_SHORT).show());
            }
        });
        binding.rvCollectionBooks.setLayoutManager(new LinearLayoutManager(this));
        binding.rvCollectionBooks.setAdapter(adapter);
        if (collectionId >= 0) {
            viewModel.getCollection(collectionId).observe(this, collection -> {
                if (collection != null) {
                    binding.toolbarCollection.setTitle(collection.getName());
                    binding.tvCollectionTitle.setText(collection.getName());
                }
            });
            viewModel.getBooksInCollection(collectionId).observe(this, adapter::setBooks);
        }
    }
}
