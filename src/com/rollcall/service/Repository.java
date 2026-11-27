package com.rollcall.service;

import com.rollcall.util.DuplicateRecordException;
import java.util.List;
import java.util.Optional;

/**
 * Generic repository interface for CRUD operations.
 */
public interface Repository<T, ID> {
    void save(T entity) throws DuplicateRecordException;
    void upsert(T entity);
    Optional<T> findById(ID id);
    List<T> findAll();
    boolean deleteById(ID id);
    int count();
}
