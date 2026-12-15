package com.coworkhub.business.service;

import java.util.List;

/**
 * Operaciones comunes de los catálogos (RF-01).
 *
 * @param <Q> DTO de entrada
 * @param <R> DTO de salida
 */
public interface CrudService<Q, R> {

    List<R> findAll();

    R findById(Long id);

    R create(Q request);

    R update(Long id, Q request);

    void delete(Long id);
}
