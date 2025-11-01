package me.aleroot.pismo.domain.repository;

import io.vertx.core.Future;
import me.aleroot.pismo.domain.model.OperationType;

import java.util.Optional;

public class OperationTypeRepository implements Findable<OperationType, Integer> {

    @Override
    public Future<Optional<OperationType>> find(Integer operationTypeId) {
        if (operationTypeId == null) {
            return Future.succeededFuture(Optional.empty());
        }
        return Future.succeededFuture(
                Optional.ofNullable(OperationType.fromId(operationTypeId))
        );
    }
}