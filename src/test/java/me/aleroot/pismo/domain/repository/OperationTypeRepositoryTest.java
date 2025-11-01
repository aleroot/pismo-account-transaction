package me.aleroot.pismo.domain.repository;

import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import me.aleroot.pismo.domain.model.OperationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(VertxExtension.class)
class OperationTypeRepositoryTest {

    private OperationTypeRepository operationTypeRepository;

    @BeforeEach
    void setUp() {
        operationTypeRepository = new OperationTypeRepository();
    }

    @Test
    @DisplayName("findById - should return OperationType for valid ID")
    void findByIdShouldSucceed(VertxTestContext testContext) {
        operationTypeRepository.find(4)
                .onSuccess(opTypeOpt -> testContext.verify(() -> {
                    assertTrue(opTypeOpt.isPresent());
                    assertEquals(OperationType.PAYMENT, opTypeOpt.get());
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }

    @Test
    @DisplayName("findById - should return empty Optional for invalid ID")
    void findByIdShouldReturnEmptyForInvalidId(VertxTestContext testContext) {
        operationTypeRepository.find(99)
                .onSuccess(opTypeOpt -> testContext.verify(() -> {
                    assertTrue(opTypeOpt.isEmpty());
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }

    @Test
    @DisplayName("findById - should return empty Optional for null ID")
    void findByIdShouldReturnEmptyForNullId(VertxTestContext testContext) {
        operationTypeRepository.find(null)
                .onSuccess(opTypeOpt -> testContext.verify(() -> {
                    assertTrue(opTypeOpt.isEmpty());
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }
}