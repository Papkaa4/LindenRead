package ru.university.lindenread.presentation.authors;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import ru.university.lindenread.databinding.ActivityAuthorDetailBinding;

public class AuthorDetailActivity extends AppCompatActivity {

    private ActivityAuthorDetailBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthorDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarAuthor.setNavigationOnClickListener(v -> finish());
    }
}
