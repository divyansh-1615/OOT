package com.rollcall.service;

import com.rollcall.model.Identifiable;
import com.rollcall.util.DuplicateRecordException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Thread-safe generic repository backed by LinkedHashMap and ArrayList.
 */
public class InMemoryRepository<T extends Identifiable<ID>, ID> implements Repository<T, ID> {
    private final Map<ID, T> store = new LinkedHashMap<>();

    @Override
    public synchronized void save(T entity) throws DuplicateRecordException {
        if (store.containsKey(entity.getId())) {
            throw new DuplicateRecordException("Duplicate entity with ID: " + entity.getId());
        }
        store.put(entity.getId(), entity);
    }

    @Override
    public synchronized void upsert(T entity) {
        store.put(entity.getId(), entity);
    }

    @Override
    public synchronized Optional<T> findById(ID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public synchronized boolean deleteById(ID id) {
        return store.remove(id) != null;
    }

    @Override
    public synchronized int count() {
        return store.size();
    }

    public synchronized void clearAndLoad(List<T> items) {
        store.clear();
        for (T item : items) {
            store.put(item.getId(), item);
        }
    }
}
