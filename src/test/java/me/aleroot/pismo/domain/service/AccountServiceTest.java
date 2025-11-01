package me.aleroot.pismo.domain.service;

import io.vertx.core.Future;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import me.aleroot.pismo.domain.dto.CreateAccountRequest;
import me.aleroot.pismo.domain.exception.NotFoundException;
import me.aleroot.pismo.domain.exception.ValidationException;
import me.aleroot.pismo.domain.model.Account;
import me.aleroot.pismo.domain.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith({VertxExtension.class, MockitoExtension.class})
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountService accountService;

    private Account testAccount;

    @BeforeEach
    void setUp() {
        testAccount = new Account(1L, "12345678900");
    }

    @Test
    @DisplayName("createAccount - should succeed with valid document number")
    void createAccountShouldSucceed(VertxTestContext testContext) {
        CreateAccountRequest request = new CreateAccountRequest("12345678900");

        // When repository.save is called, return the test account
        when(accountRepository.save(any(Account.class)))
                .thenReturn(Future.succeededFuture(testAccount));

        accountService.createAccount(request)
                .onSuccess(account -> testContext.verify(() -> {
                    assertEquals("12345678900", account.documentNumber());
                    assertNotNull(account.accountId());
                    verify(accountRepository).save(any(Account.class));
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }

    @Test
    @DisplayName("createAccount - should fail with null document number")
    void createAccountShouldFailWithNullDocument(VertxTestContext testContext) {
        CreateAccountRequest request = new CreateAccountRequest(null);

        accountService.createAccount(request)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(ValidationException.class, throwable);
                    assertEquals("Document number is required.", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(account -> testContext.failNow("Should have failed"));
    }

    @Test
    @DisplayName("createAccount - should fail with blank document number")
    void createAccountShouldFailWithBlankDocument(VertxTestContext testContext) {
        CreateAccountRequest request = new CreateAccountRequest("   ");

        accountService.createAccount(request)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(ValidationException.class, throwable);
                    assertEquals("Document number is required.", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(account -> testContext.failNow("Should have failed"));
    }

    @Test
    @DisplayName("getAccount - should succeed for existing ID")
    void getAccountShouldSucceed(VertxTestContext testContext) {
        when(accountRepository.find(1L))
                .thenReturn(Future.succeededFuture(Optional.of(testAccount)));

        accountService.getAccount(1L)
                .onSuccess(account -> testContext.verify(() -> {
                    assertEquals(1L, account.accountId());
                    assertEquals("12345678900", account.documentNumber());
                    verify(accountRepository).find(1L);
                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }

    @Test
    @DisplayName("getAccount - should fail with 404 for non-existing ID")
    void getAccountShouldFailNotFound(VertxTestContext testContext) {
        when(accountRepository.find(99L))
                .thenReturn(Future.succeededFuture(Optional.empty()));

        accountService.getAccount(99L)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(NotFoundException.class, throwable);
                    assertEquals("Account not found with ID: 99", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(account -> testContext.failNow("Should have failed"));
    }

    @Test
    @DisplayName("getAccount - should fail with validation for null ID")
    void getAccountShouldFailWithNullId(VertxTestContext testContext) {
        accountService.getAccount(null)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(ValidationException.class, throwable);
                    assertEquals("Invalid Account ID.", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(account -> testContext.failNow("Should have failed"));
    }

    @Test
    @DisplayName("getAccount - should fail with validation for zero ID")
    void getAccountShouldFailWithZeroId(VertxTestContext testContext) {
        accountService.getAccount(0L)
                .onFailure(throwable -> testContext.verify(() -> {
                    assertInstanceOf(ValidationException.class, throwable);
                    assertEquals("Invalid Account ID.", throwable.getMessage());
                    testContext.completeNow();
                }))
                .onSuccess(account -> testContext.failNow("Should have failed"));
    }
}