package me.aleroot.pismo.domain.repository;

import io.vertx.core.Future;
import io.vertx.jdbcclient.JDBCPool;
import io.vertx.sqlclient.Pool;
import io.vertx.sqlclient.Row;
import io.vertx.sqlclient.Tuple;
import me.aleroot.pismo.domain.model.Account;

import java.util.Optional;

public class AccountRepository implements Savable<Account>, Findable<Account, Long> {

    private static final String FIND_BY_ID_SQL = "SELECT account_id, document_number FROM ACCOUNTS WHERE account_id = $1";
    private static final String INSERT_SQL = "INSERT INTO ACCOUNTS (document_number) VALUES ($1)";

    private final Pool dbPool;

    public AccountRepository(Pool dbPool) {
        this.dbPool = dbPool;
    }

    @Override
    public Future<Optional<Account>> find(Long accountId) {
        return dbPool.preparedQuery(FIND_BY_ID_SQL)
                .execute(Tuple.of(accountId))
                .map(rowSet -> {
                    if (rowSet.size() == 0) {
                        return Optional.empty();
                    }
                    return Optional.of(mapRowToAccount(rowSet.iterator().next()));
                });
    }

    @Override
    public Future<Account> save(Account account) {
        return dbPool.preparedQuery(INSERT_SQL)
                .execute(Tuple.of(account.documentNumber()))
                .map(rowSet -> {
                    final Row generatedKeys = rowSet.property(JDBCPool.GENERATED_KEYS);
                    final Long newId = generatedKeys.getLong(0);

                    return new Account(newId, account.documentNumber());
                });
    }

    private Account mapRowToAccount(Row row) {
        return new Account(
                row.getLong("account_id"),
                row.getString("document_number")
        );
    }
}