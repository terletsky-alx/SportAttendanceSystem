package com.sport.server.dao;

import java.util.List;

/**
 * Обобщённый CRUD-интерфейс для всех DAO-классов (паттерн DAO + Generics).
 *
 * @param <T> тип модели предметной области
 */
public interface IDao<T> {

    T findById(int id);

    List<T> findAll();

    boolean save(T entity);

    boolean delete(int id);
}
