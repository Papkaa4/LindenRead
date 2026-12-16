package ru.university.lindenread.presentation.collections;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

import ru.university.lindenread.data.repository.CollectionRepositoryImpl;
import ru.university.lindenread.domain.model.Collection;
import ru.university.lindenread.domain.repository.CollectionRepository;

public class CollectionsViewModel extends AndroidViewModel {

    private final CollectionRepository repository;
    private final LiveData<List<Collection>> collections;

    public CollectionsViewModel(@NonNull Application application) {
        super(application);
        this.repository = new CollectionRepositoryImpl(application);
        this.collections = repository.getAllCollections();
    }

    public LiveData<List<Collection>> getCollections() {
        return collections;
    }

    public void createCollection(String name, String description) {
        repository.createCollection(name, description, "ic_collection_default", "#1B6B93");
    }

    public void deleteCollection(long collectionId) {
        repository.deleteCollection(collectionId);
    }
}
