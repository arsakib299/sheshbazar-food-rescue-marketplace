package com.sheshbazar.repository;

import java.util.Optional;

/** Generic repository interface (Generics + Interface): every aggregate can be loaded by id. */
public interface Repository<T> {
    Optional<T> findById(long id);
}
