package com.ims.repo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Minimal repository contract.
 */
public interface Repository<T> {
    void save(T t);
    Optional<T> findById(UUID id);
    List<T> findAll();
    void remove(UUID id);
}
