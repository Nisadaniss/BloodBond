package org.example.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

public class RefreshableImpl<T> implements Refreshable<T> {
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void refresh(T entity) {
        entityManager.refresh(entity);
    }
}
