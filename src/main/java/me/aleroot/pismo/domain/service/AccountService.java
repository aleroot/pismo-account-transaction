package me.aleroot.pismo.domain.service;

import io.vertx.core.Future;
import me.aleroot.pismo.domain.dto.CreateAccountRequest;
import me.aleroot.pismo.domain.exception.NotFoundException;
import me.aleroot.pismo.domain.exception.ValidationException;
import me.aleroot.pismo.domain.model.Account;
import me.aleroot.pismo.domain.repository.AccountRepository;

public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public Future<Account> createAccount(CreateAccountRequest request) {
        if (request.documentNumber() == null || request.documentNumber().isBlank()) {
            return Future.failedFuture(new ValidationException("Document number is required."));
        }

        Account newAccount = new Account(null, request.documentNumber());
        return accountRepository.save(newAccount);
    }

    public Future<Account> getAccount(Long accountId) {
        if (accountId == null || accountId <= 0) {
            return Future.failedFuture(new ValidationException("Invalid Account ID."));
        }

        return accountRepository.find(accountId)
                .compose(optAccount -> optAccount.map(Future::succeededFuture).orElseGet(() -> Future.failedFuture(new NotFoundException("Account not found with ID: " + accountId))));
    }
}