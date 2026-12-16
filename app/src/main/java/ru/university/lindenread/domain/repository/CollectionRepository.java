package ru.university.lindenread.domain.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import ru.university.lindenread.domain.model.Collection;

public interface CollectionRepository {
    LiveData<List<Collection>> getAllCollections();
    LiveData<Collection> getCollection(long collectionId);
    void createCollection(String name, String description, String iconName, String colorHex);
    void deleteCollection(long collectionId);
    interface CreateCallback { void onCreated(Long collectionId); }
    void createCollection(String name, String description, String iconName, String colorHex, CreateCallback callback);
}
