package ru.university.lindenread.presentation.library;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;
import ru.university.lindenread.R;
import ru.university.lindenread.domain.model.Book;
import ru.university.lindenread.domain.model.Collection;
import ru.university.lindenread.domain.model.ReadingStatus;
import ru.university.lindenread.domain.repository.BookRepository;

/** Handles card actions through the existing repositories/ViewModels. */
public final class BookActionHandler {
    private BookActionHandler() { }

    public static void handle(Fragment host, Book book, String action, BookActionsViewModel viewModel) {
        if (host.getView() == null || book == null) return;
        if ("favorite".equals(action)) {
            viewModel.toggleFavorite(book.getId(), ok -> message(host, ok ? "Избранное обновлено" : "Не удалось обновить избранное"));
        } else if (action != null && action.startsWith("status:")) {
            try {
                ReadingStatus status = ReadingStatus.valueOf(action.substring(7));
                viewModel.setStatus(book.getId(), status, ok -> message(host, ok ? "Статус обновлён" : "Не удалось изменить статус"));
            } catch (IllegalArgumentException error) { message(host, "Неизвестный статус книги"); }
        } else if ("trash".equals(action)) {
            new AlertDialog.Builder(host.requireContext()).setTitle("Переместить в корзину?")
                    .setMessage(book.getTitle()).setNegativeButton("Отмена", null)
                    .setPositiveButton("В корзину", (dialog, which) -> viewModel.moveToTrash(book.getId(), ok -> message(host, ok ? "Книга перемещена в корзину" : "Не удалось переместить книгу")))
                    .show();
        } else if ("collection".equals(action)) showCollections(host, book, viewModel);
        else if (action != null && action.startsWith("remove-collection:")) {
            try {
                long collectionId = Long.parseLong(action.substring("remove-collection:".length()));
                viewModel.removeFromCollection(book.getId(), collectionId, ok -> message(host, ok ? "Книга удалена из коллекции" : "Не удалось удалить книгу из коллекции"));
            } catch (NumberFormatException error) { message(host, "Не удалось определить коллекцию"); }
        }
    }

    private static void showCollections(Fragment host, Book book, BookActionsViewModel vm) {
        final Observer<List<Collection>>[] holder = new Observer[1];
        holder[0] = collections -> {
            if (host.getView() == null || collections == null) return;
            vm.getCollections().removeObserver(holder[0]);
            String[] labels = new String[collections.size() + 1];
            for (int i = 0; i < collections.size(); i++) labels[i] = collections.get(i).getName();
            labels[collections.size()] = "＋ Создать коллекцию";
            new AlertDialog.Builder(host.requireContext()).setTitle("Добавить в коллекцию")
                    .setItems(labels, (dialog, index) -> {
                        if (index == collections.size()) createAndAdd(host, book, vm);
                        else vm.addToCollection(book.getId(), collections.get(index).getId(), ok -> message(host, ok ? "Книга добавлена в коллекцию" : "Не удалось добавить книгу"));
                    }).setNegativeButton("Отмена", null).show();
        };
        vm.getCollections().observe(host.getViewLifecycleOwner(), holder[0]);
    }

    private static void createAndAdd(Fragment host, Book book, BookActionsViewModel vm) {
        View form = LayoutInflater.from(host.requireContext()).inflate(R.layout.dialog_create_collection, null, false);
        EditText name = form.findViewById(R.id.et_collection_name);
        EditText description = form.findViewById(R.id.et_collection_desc);
        AlertDialog dialog = new AlertDialog.Builder(host.requireContext()).setView(form)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Создать и добавить", (ignoredDialog, which) -> {
                    String value = name.getText() == null ? "" : name.getText().toString().trim();
                    String desc = description.getText() == null ? "" : description.getText().toString().trim();
                    if (value.isEmpty()) { message(host, "Введите название коллекции"); return; }
                    vm.createCollectionAndAdd(book.getId(), value, desc, ok -> message(host, ok ? "Коллекция создана, книга добавлена" : "Не удалось создать коллекцию"));
                }).show();
        LindenDialogStyler.style(dialog, host.requireContext());
    }

    public static void message(Fragment host, boolean success, String successText, String failureText) {
        message(host, success ? successText : failureText);
    }
    private static void message(Fragment host, String text) {
        if (host.getView() != null) Snackbar.make(host.requireView(), text, Snackbar.LENGTH_SHORT).show();
        else Toast.makeText(host.requireContext(), text, Toast.LENGTH_SHORT).show();
    }
}
