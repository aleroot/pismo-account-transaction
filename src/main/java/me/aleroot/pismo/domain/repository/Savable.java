package me.aleroot.pismo.domain.repository;

import io.vertx.core.Future;

public interface Savable<T> {
    Future<T> save(T account);
}
