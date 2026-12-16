package ru.university.lindenread.presentation.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.navigation.NavigationView;

import ru.university.lindenread.R;
import ru.university.lindenread.data.storage.FileOpenManager;
import ru.university.lindenread.databinding.ActivityMainBinding;
import ru.university.lindenread.presentation.authors.AuthorsFragment;
import ru.university.lindenread.presentation.collections.CollectionsFragment;
import ru.university.lindenread.presentation.formats.FormatsFragment;
import ru.university.lindenread.presentation.home.HomeFragment;
import ru.university.lindenread.presentation.library.LibraryFragment;
import ru.university.lindenread.presentation.library.FavoritesFragment;
import ru.university.lindenread.presentation.library.ReadBooksFragment;
import ru.university.lindenread.presentation.trash.TrashFragment;
import ru.university.lindenread.presentation.settings.SettingsFragment;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.linden_purple_primary));
        binding.toolbar.setTitleTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.white));
        binding.navigationView.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.linden_light_surface));

        setSupportActionBar(binding.toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, binding.drawerLayout, binding.toolbar,
                R.string.app_name, R.string.app_name
        );
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        binding.navigationView.setNavigationItemSelectedListener(this);

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                switchFragment(new HomeFragment(), "Home", "Главная");
                return true;
            } else if (itemId == R.id.nav_library) {
                switchFragment(new LibraryFragment(), "Library", "Все книги");
                return true;
            } else if (itemId == R.id.nav_collections) {
                switchFragment(new CollectionsFragment(), "Collections", "Коллекции");
                return true;
            } else if (itemId == R.id.nav_trash) {
                switchFragment(new TrashFragment(), "Trash", "Корзина");
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            switchFragment(new HomeFragment(), "Home", "Главная");
        }

        FileOpenManager.handleIncomingIntent(this, getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        FileOpenManager.handleIncomingIntent(this, intent);
    }

    public void navigateToLibraryWithFilter(String formatFilter) {
        LibraryFragment libraryFragment = new LibraryFragment();
        if (formatFilter != null) {
            Bundle args = new Bundle();
            args.putString("extra_format_filter", formatFilter);
            libraryFragment.setArguments(args);
        }
        switchFragment(libraryFragment, "Library", "Все книги (" + formatFilter + ")");
        binding.bottomNavigation.setSelectedItemId(R.id.nav_library);
    }

    private void switchFragment(Fragment fragment, String tag, String title) {
        if (binding.toolbar != null) {
            binding.toolbar.setTitle(title);
        }
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment, tag)
                .commit();
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_home) {
            switchFragment(new HomeFragment(), "Home", "Главная");
            binding.bottomNavigation.setSelectedItemId(R.id.nav_home);
        } else if (id == R.id.nav_library) {
            switchFragment(new LibraryFragment(), "Library", "Все книги");
            binding.bottomNavigation.setSelectedItemId(R.id.nav_library);
        } else if (id == R.id.nav_favorites) {
            switchFragment(new FavoritesFragment(), "Favorites", "Избранное");
        } else if (id == R.id.nav_read_books) {
            switchFragment(new ReadBooksFragment(), "ReadBooks", "Прочитанные");
        } else if (id == R.id.nav_collections) {
            switchFragment(new CollectionsFragment(), "Collections", "Коллекции");
            binding.bottomNavigation.setSelectedItemId(R.id.nav_collections);
        } else if (id == R.id.nav_authors) {
            switchFragment(new AuthorsFragment(), "Authors", "Авторы");
        } else if (id == R.id.nav_formats) {
            switchFragment(new FormatsFragment(), "Formats", "Форматы");
        } else if (id == R.id.nav_trash) {
            switchFragment(new TrashFragment(), "Trash", "Корзина");
            binding.bottomNavigation.setSelectedItemId(R.id.nav_trash);
        } else if (id == R.id.nav_reader_settings) {
            switchFragment(new SettingsFragment(), "Settings", "Настройки");
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}
