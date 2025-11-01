package me.aleroot.pismo.domain.repository;

import io.vertx.core.Future;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import io.vertx.sqlclient.Pool;
import io.vertx.sqlclient.PreparedQuery;
import io.vertx.sqlclient.Row;
import io.vertx.sqlclient.RowIterator;
import io.vertx.sqlclient.RowSet;
import io.vertx.sqlclient.SqlConnection;
import io.vertx.sqlclient.Tuple;
import me.aleroot.pismo.domain.model.Transaction;
import me.aleroot.pismo.domain.model.OperationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith({VertxExtension.class, MockitoExtension.class})
class TransactionRepositoryTest {

    @Mock
    private Pool dbPool;

    @Mock
    private SqlConnection sqlConnection;

    @Mock
    private PreparedQuery<RowSet<Row>> preparedQuery;

    @Mock
    private RowSet<Row> rowSet;

    @Mock
    private RowIterator<Row> rowIterator;

    @Captor
    private ArgumentCaptor<List<Tuple>> batchCaptor;

    @InjectMocks
    private TransactionRepository transactionRepository;

    @Test
    void saveAll_shouldAtomicallySaveTransferAsBatch_whenSuccessful(VertxTestContext testContext) {
        Long sourceAccountId = 1L;
        Integer withdrawalOpId = OperationType.WITHDRAWAL.getId();
        Transaction sourceAccountWithdrawal = new Transaction(sourceAccountId, withdrawalOpId, new BigDecimal("-100.00"));

        Long destinationAccountId = 2L;
        Integer paymentOpId = OperationType.PAYMENT.getId();
        Transaction destinationAccountPayment = new Transaction(destinationAccountId, paymentOpId, new BigDecimal("100.00"));

        List<Transaction> transferBatch = List.of(sourceAccountWithdrawal, destinationAccountPayment);

        Long generatedWithdrawalId = 101L;
        Long generatedPaymentId = 102L;

        Row withdrawalKeyRow = mock(Row.class);
        when(withdrawalKeyRow.getLong(0)).thenReturn(generatedWithdrawalId);

        Row paymentKeyRow = mock(Row.class);
        when(paymentKeyRow.getLong(0)).thenReturn(generatedPaymentId);

        when(dbPool.withTransaction(any(Function.class)))
                .thenAnswer(invocation -> {
                    Function<SqlConnection, Future<List<Transaction>>> handler = invocation.getArgument(0);
                    return handler.apply(sqlConnection);
                });

        when(sqlConnection.preparedQuery(anyString())).thenReturn(preparedQuery);
        when(preparedQuery.executeBatch(batchCaptor.capture())).thenReturn(Future.succeededFuture(rowSet));

        when(rowSet.iterator()).thenReturn(rowIterator);
        when(rowIterator.hasNext()).thenReturn(true, true, false); // Has withdrawal, has payment, no more
        when(rowIterator.next()).thenReturn(withdrawalKeyRow, paymentKeyRow); // Returns withdrawal, then payment

        when(rowSet.next()).thenReturn(null);

        Future<List<Transaction>> future = transactionRepository.save(transferBatch);

        testContext.assertComplete(future)
                .onSuccess(savedTransactions -> testContext.verify(() -> {
                    assertNotNull(savedTransactions);
                    assertEquals(2, savedTransactions.size());

                    // Verify the withdrawal transaction
                    Transaction savedWithdrawal = savedTransactions.get(0);
                    assertAll("Withdrawal Transaction (Debit)",
                            () -> assertEquals(generatedWithdrawalId, savedWithdrawal.transactionId()),
                            () -> assertEquals(sourceAccountWithdrawal.accountId(), savedWithdrawal.accountId()),
                            () -> assertEquals(sourceAccountWithdrawal.amount(), savedWithdrawal.amount()),
                            () -> assertEquals(sourceAccountWithdrawal.operationTypeId(), savedWithdrawal.operationTypeId())
                    );

                    Transaction savedPayment = savedTransactions.get(1);
                    assertAll("Payment Transaction (Credit)",
                            () -> assertEquals(generatedPaymentId, savedPayment.transactionId()),
                            () -> assertEquals(destinationAccountPayment.accountId(), savedPayment.accountId()),
                            () -> assertEquals(destinationAccountPayment.amount(), savedPayment.amount()),
                            () -> assertEquals(destinationAccountPayment.operationTypeId(), savedPayment.operationTypeId())
                    );

                    List<Tuple> capturedBatch = batchCaptor.getValue();
                    assertEquals(2, capturedBatch.size());

                    assertAll("Withdrawal Tuple",
                            () -> assertEquals(sourceAccountWithdrawal.accountId(), capturedBatch.getFirst().getLong(0)),
                            () -> assertEquals(sourceAccountWithdrawal.operationTypeId(), capturedBatch.getFirst().getInteger(1)),
                            () -> assertEquals(sourceAccountWithdrawal.amount(), capturedBatch.getFirst().getBigDecimal(2))
                    );

                    assertAll("Payment Tuple",
                            () -> assertEquals(destinationAccountPayment.accountId(), capturedBatch.get(1).getLong(0)),
                            () -> assertEquals(destinationAccountPayment.operationTypeId(), capturedBatch.get(1).getInteger(1)),
                            () -> assertEquals(destinationAccountPayment.amount(), capturedBatch.get(1).getBigDecimal(2))
                    );

                    testContext.completeNow();
                }))
                .onFailure(testContext::failNow);
    }
}