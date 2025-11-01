package me.aleroot.pismo.domain.repository;

import io.vertx.core.Future;
import io.vertx.jdbcclient.JDBCPool;
import io.vertx.sqlclient.*;
import me.aleroot.pismo.domain.model.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public record TransactionRepository(Pool dbPool) implements Savable<Transaction> {

    private static final String INSERT_SQL = """
            INSERT INTO TRANSACTIONS (account_id, operation_type_id, amount, event_date)
            VALUES ($1, $2, $3, $4)
            """;

    private Transaction withId(final Transaction original, final Long newId) {
        return new Transaction(
                newId,
                original.accountId(),
                original.operationTypeId(),
                original.amount(),
                original.eventDate()
        );
    }

    @Override
    public Future<Transaction> save(Transaction transaction) {
        final Tuple params = Tuple.of(
                transaction.accountId(),
                transaction.operationTypeId(),
                transaction.amount(),
                transaction.eventDate()
        );

        return dbPool.withTransaction(tx ->
                tx.preparedQuery(INSERT_SQL)
                        .execute(params)
                        .map(rowSet -> {
                            final Row generatedKeys = rowSet.property(JDBCPool.GENERATED_KEYS);
                            final Long newId = generatedKeys.getLong(0);

                            return withId(transaction, newId);
                        })
        );
    }

    Future<List<Transaction>> save(List<Transaction> transactions) {
        return dbPool.withTransaction(client -> {
            List<Tuple> batch = transactions.stream()
                    .map(tx -> Tuple.of(
                            tx.accountId(),
                            tx.operationTypeId(),
                            tx.amount(),
                            tx.eventDate()
                    ))
                    .collect(Collectors.toList());

            return client.preparedQuery(INSERT_SQL)
                    .executeBatch(batch)
                    .map(rowSet -> mapBatchResultToTransactions(rowSet, transactions));
        });
    }

    private List<Transaction> mapBatchResultToTransactions(RowSet<Row> rowSet, List<Transaction> originals) {
        final List<Transaction> savedTxs = new ArrayList<>();
        RowSet<Row> current = rowSet;
        int index = 0;

        do {
            for (Row keys : current) {
                Long newId = keys.getLong(0);

                if (index < originals.size()) {
                    savedTxs.add(withId(originals.get(index), newId));
                    index++;
                }
            }
            current = current.next();
        } while (current != null);

        return savedTxs;
    }
}