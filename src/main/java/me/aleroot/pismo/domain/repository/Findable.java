package me.aleroot.pismo.domain.repository;

import io.vertx.core.Future;

import java.util.Optional;

public interface Findable <T, I>{
    Future<Optional<T>> find(I accountId);
}
