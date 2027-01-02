package org.example.repository;

public interface Refreshable<T> {
    /** Bellekteki nesneyi veritabanındaki güncel haliyle yeniler. */
    void refresh(T entity);
}
