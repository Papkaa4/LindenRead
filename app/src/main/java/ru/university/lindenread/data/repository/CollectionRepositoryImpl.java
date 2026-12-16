package ru.university.lindenread.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.ArrayList;
import java.util.List;

import ru.university.lindenread.common.AppExecutors;
import ru.university.lindenread.data.db.AppDatabase;
import ru.university.lindenread.data.db.dao.CollectionDao;
import ru.university.lindenread.data.db.entity.CollectionEntity;
import ru.university.lindenread.domain.model.Collection;
import ru.university.lindenread.domain.repository.CollectionRepository;

public class CollectionRepositoryImpl implements CollectionRepository {

    private final CollectionDao collectionDao;
    private final AppExecutors executors;

    public CollectionRepositoryImpl(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.collectionDao = db.collectionDao();
        this.executors = AppExecutors.getInstance();
    }

    @Override
    public LiveData<List<Collection>> getAllCollections() {
        return androidx.lifecycle.Transformations.map(collectionDao.getAllCollections(), input -> {
            List<Collection> result = new ArrayList<>();
            if (input != null) {
                for (CollectionEntity ce : input) {
                    Collection c = new Collection();
                    c.setId(ce.id);
                    c.setName(ce.name);
                    c.setDescription(ce.description);
                    c.setCreatedAt(ce.createdAt);
                    c.setIconName(ce.iconName);
                    c.setColorHex(ce.colorHex);
                    result.add(c);
                }
            }
            return result;
        });
    }

    @Override public LiveData<Collection> getCollection(long collectionId) {
        return androidx.lifecycle.Transformations.map(collectionDao.observeCollectionById(collectionId), entity -> {
            if (entity == null) return null;
            Collection c = new Collection(); c.setId(entity.id); c.setName(entity.name); c.setDescription(entity.description);
            c.setCreatedAt(entity.createdAt); c.setIconName(entity.iconName); c.setColorHex(entity.colorHex); return c;
        });
    }

    @Override
    public void createCollection(final String name, final String description, final String iconName, final String colorHex) {
        createCollection(name, description, iconName, colorHex, null);
    }

    @Override public void createCollection(final String name, final String description, final String iconName, final String colorHex, final CreateCallback callback) {
        executors.diskIO().execute(() -> {
            Long id = null;
            try {
                CollectionEntity entity = new CollectionEntity();
                entity.name = name;
                entity.description = description;
                entity.createdAt = System.currentTimeMillis();
                entity.iconName = iconName != null ? iconName : "ic_collection_default";
                entity.colorHex = colorHex != null ? colorHex : "#1B6B93";
                long inserted = collectionDao.insertCollection(entity);
                if (inserted > 0) id = inserted;
            } catch (Exception ignored) { }
            if (callback != null) { Long result = id; executors.mainThread().execute(() -> callback.onCreated(result)); }
        });
    }

    @Override
    public void deleteCollection(final long collectionId) {
        executors.diskIO().execute(() -> collectionDao.deleteCollection(collectionId));
    }
}
