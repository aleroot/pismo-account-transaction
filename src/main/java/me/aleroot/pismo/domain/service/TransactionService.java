package me.aleroot.pismo.domain.service;

import io.vertx.core.Future;
import me.aleroot.pismo.domain.dto.CreateTransactionRequest;
import me.aleroot.pismo.domain.exception.ValidationException;
import me.aleroot.pismo.domain.model.OperationType;
import me.aleroot.pismo.domain.model.Transaction;
import me.aleroot.pismo.domain.repository.AccountRepository;
import me.aleroot.pismo.domain.repository.OperationTypeRepository;
import me.aleroot.pismo.domain.repository.TransactionRepository;

import java.math.BigDecimal;

public class TransactionService {

    private final AccountRepository accountRepository;
    private final OperationTypeRepository operationTypeRepository;
    private final TransactionRepository transactionRepository;

    public TransactionService(AccountRepository accountRepository,
                              OperationTypeRepository operationTypeRepository,
                              TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.operationTypeRepository = operationTypeRepository;
        this.transactionRepository = transactionRepository;
    }

    public Future<Transaction> createTransaction(CreateTransactionRequest request) {
        if (request.accountId() == null || request.accountId() <= 0) {
            return Future.failedFuture(new ValidationException("Invalid Account ID."));
        }
        if (request.operationTypeId() == null) {
            return Future.failedFuture(new ValidationException("Invalid Operation Type ID."));
        }
        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            return Future.failedFuture(new ValidationException("Amount must be a positive value."));
        }

        return accountRepository.find(request.accountId())
                .compose(accountOpt -> {
                    if (accountOpt.isEmpty()) {
                        return Future.failedFuture(new ValidationException("Account not found with ID: " + request.accountId()));
                    }

                    return operationTypeRepository.find(request.operationTypeId())
                            .compose(opTypeOpt -> {
                                if (opTypeOpt.isEmpty()) {
                                    return Future.failedFuture(new ValidationException("Operation Type not found with ID: " + request.operationTypeId()));
                                }

                                OperationType opType = opTypeOpt.get();
                                BigDecimal finalAmount = opType.getAmountType().normalize(request.amount());

                                Transaction newTransaction = new Transaction(
                                        request.accountId(),
                                        request.operationTypeId(),
                                        finalAmount
                                );

                                return transactionRepository.save(newTransaction);
                            });
                });
    }
}