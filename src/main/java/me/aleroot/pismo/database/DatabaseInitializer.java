package me.aleroot.pismo.database;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.sqlclient.Pool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DatabaseInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseInitializer.class);
    private static final String SCHEMA_FILE = "db/schema.sql";
    private static final String DATA_FILE = "db/data.sql";

    public static Future<Void> run(Vertx vertx, Pool pool) {
        return readFile(vertx, SCHEMA_FILE)
                .compose(schemaSql -> executeSql(pool, schemaSql, SCHEMA_FILE))
                .compose(v -> readFile(vertx, DATA_FILE))
                .compose(dataSql -> executeSql(pool, dataSql, DATA_FILE))
                .onSuccess(v -> logger.info("✅ Database initialized successfully."))
                .onFailure(err -> logger.error("🔥 Failed to initialize database.", err));
    }

    private static Future<String> readFile(Vertx vertx, String fileName) {
        return vertx.fileSystem().readFile(fileName).map(Buffer::toString);
    }

    private static Future<Void> executeSql(Pool pool, String sql, String fileName) {
        logger.info("Executing SQL: {}", fileName);
        return pool.query(sql).execute()
                .mapEmpty();
    }
}