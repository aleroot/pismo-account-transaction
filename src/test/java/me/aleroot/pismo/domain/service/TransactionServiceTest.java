package me.aleroot.pismo.domain.service;

import io.vertx.core.Future;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import me.aleroot.pismo.domain.dto.CreateTransactionRequest;
import me.aleroot.pismo.domain.exception.ValidationException;
import me.aleroot.pismo.domain.model.Account;
import me.aleroot.pismo.domain.model.OperationType;
import me.aleroot.pismo.domain.model.Transaction;
import me.aleroot.pismo.domain.repository.AccountRepository;
import me.aleroot.pismo.domain.repository.OperationTypeRepository;
import me.aleroot.pismo.domain.repository.TransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith({VertxExtension.class, MockitoExtension.class})
class TransactionServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private OperationTypeRepository operationTypeRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransactionService transactionService;

    @Test
    @DisplayName("createTransaction - should create PAYMENT (positive) transaction successfully")
    void createPaymentTransactionShouldSucceed(VertxTestContext testContext) {
        CreateTransactionRequest request = new CreateTransactionRequest(1L, 4, new BigDecimal("100.50"));
        Account account = new Account(1L, "123");
        OperationType opType = OperationType.PAYMENT;

        when(accountRepository.find(1L)).thenReturn(Future.succeededFuture(Optional.of(account)));
        when(operationTypeRepository.find(4)).thenReturn(Future.succeededFuture(Optional.of(opType)));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction tx = invocation.getArgument(0);
            assertEquals(new BigDecimal("100.50"), tx.amount());
            assertEquals(1L, tx.accountId());
            assertEquals(4, tx.operationTypeId());
            return Future.succeededFuture(new Transaction(100L, tx.accountId(), tx.operationTypeId(), tx.amount(), tx.eventDate()));
        });

        transactionService.createTransaction(request)
                .onSuccess(result -> testContext.verify(() -> {
                    assertEquals(100L, result.transactionId());
                    assertEquals(new BigDecimal("100.50"), result.amount());
                    verify(accountRepository).find(1L);
                    verify(operationTypeRepository).find(4);
                    verify(transactionRepository).save(any(Transaction.class));
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }

    @Test
    @DisplayName("createTransaction - should create PURCHASE (negative) transaction successfully")
    void createPurchaseTransactionShouldSucceed(VertxTestContext testContext) {
        CreateTransactionRequest request = new CreateTransactionRequest(1L, 1, new BigDecimal("50.25"));
        Account account = new Account(1L, "123");
        OperationType opType = OperationType.PURCHASE;

        when(accountRepository.find(1L)).thenReturn(Future.succeededFuture(Optional.of(account)));
        when(operationTypeRepository.find(1)).thenReturn(Future.succeededFuture(Optional.of(opType)));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction tx = invocation.getArgument(0);
            assertEquals(new BigDecimal("-50.25"), tx.amount());
            assertEquals(1L, tx.accountId());
            assertEquals(1, tx.operationTypeId());
            return Future.succeededFuture(new Transaction(101L, tx.accountId(), tx.operationTypeId(), tx.amount(), tx.eventDate()));
        });

        transactionService.createTransaction(request)
                .onSuccess(result -> testContext.verify(() -> {
                    assertEquals(101L, result.transactionId());
                    assertEquals(new BigDecimal("-50.25"), result.amount());
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }

    @Test
    @DisplayName("createTransaction - should create INSTALLMENT PURCHASE (negative) transaction successfully")
    void createInstallmentPurchaseTransactionShouldSucceed(VertxTestContext testContext) {
        CreateTransactionRequest request = new CreateTransactionRequest(1L, 2, new BigDecimal("75.00"));
        Account account = new Account(1L, "123");
        OperationType opType = OperationType.INSTALLMENT_PURCHASE;

        when(accountRepository.find(1L)).thenReturn(Future.succeededFuture(Optional.of(account)));
        when(operationTypeRepository.find(2)).thenReturn(Future.succeededFuture(Optional.of(opType)));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction tx = invocation.getArgument(0);
            // 75.00 * -1 = -75.00
            assertEquals(0, new BigDecimal("-75.00").compareTo(tx.amount()));
            assertEquals(1L, tx.accountId());
            assertEquals(2, tx.operationTypeId());
            return Future.succeededFuture(new Transaction(102L, tx.accountId(), tx.operationTypeId(), tx.amount(), tx.eventDate()));
        });

        transactionService.createTransaction(request)
                .onSuccess(result -> testContext.verify(() -> {
                    assertEquals(102L, result.transactionId());
                    assertEquals(0, new BigDecimal("-75.00").compareTo(result.amount()));
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }

    @Test
    @DisplayName("createTransaction - should create WITHDRAWAL (negative) transaction successfully")
    void createWithdrawalTransactionShouldSucceed(VertxTestContext testContext) {
        CreateTransactionRequest request = new CreateTransactionRequest(1L, 3, new BigDecimal("20.00"));
        Account account = new Account(1L, "123");
        OperationType opType = OperationType.WITHDRAWAL;

        when(accountRepository.find(1L)).thenReturn(Future.succeededFuture(Optional.of(account)));
        when(operationTypeRepository.find(3)).thenReturn(Future.succeededFuture(Optional.of(opType)));

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction tx = invocation.getArgument(0);
            // 20.00 * -1 = -20.00
            assertEquals(0, new BigDecimal("-20.00").compareTo(tx.amount()));
            assertEquals(1L, tx.accountId());
            assertEquals(3, tx.operationTypeId());
            return Future.succeededFuture(new Transaction(103L, tx.accountId(), tx.operationTypeId(), tx.amount(), tx.eventDate()));
        });

        transactionService.createTransaction(request)
                .onSuccess(result -> testContext.verify(() -> {
                    assertEquals(103L, result.transactionId());
                    assertEquals(0, new BigDecimal("-20.00").compareTo(result.amount()));
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }

    @Test
    @DisplayName("createTransaction - should fail validation for negative amount")
    void createTransactionShouldFailOnNegativeAmount(VertxTestContext testContext) {
        CreateTransactionRequest request = new CreateTransactionRequest(1L, 1, new BigDecimal("-10.00"));

        transactionService.createTransaction(request)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(ValidationException.class, throwable);
                    assertEquals("Amount must be a positive value.", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(_ -> testContext.failNow("Should have failed"));
    }

    @Test
    @DisplayName("createTransaction - should fail validation for zero amount")
    void createTransactionShouldFailOnZeroAmount(VertxTestContext testContext) {
        CreateTransactionRequest request = new CreateTransactionRequest(1L, 1, BigDecimal.ZERO);

        transactionService.createTransaction(request)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(ValidationException.class, throwable);
                    assertEquals("Amount must be a positive value.", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(_ -> testContext.failNow("Should have failed"));
    }

    @Test
    @DisplayName("createTransaction - should fail when account not found")
    void createTransactionShouldFailWhenAccountNotFound(VertxTestContext testContext) {
        CreateTransactionRequest request = new CreateTransactionRequest(99L, 1, new BigDecimal("10.00"));

        when(accountRepository.find(99L)).thenReturn(Future.succeededFuture(Optional.empty()));

        transactionService.createTransaction(request)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(ValidationException.class, throwable);
                    assertEquals("Account not found with ID: 99", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(_ -> testContext.failNow("Should have failed"));
    }

    @Test
    @DisplayName("createTransaction - should fail when operation type not found")
    void createTransactionShouldFailWhenOperationTypeNotFound(VertxTestContext testContext) {
        CreateTransactionRequest request = new CreateTransactionRequest(1L, 99, new BigDecimal("10.00"));
        Account account = new Account(1L, "123");

        when(accountRepository.find(1L)).thenReturn(Future.succeededFuture(Optional.of(account)));
        when(operationTypeRepository.find(99)).thenReturn(Future.succeededFuture(Optional.empty()));

        transactionService.createTransaction(request)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(ValidationException.class, throwable);
                    assertEquals("Operation Type not found with ID: 99", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(_ -> testContext.failNow("Should have failed"));
    }
}
