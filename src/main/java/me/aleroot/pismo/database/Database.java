package me.aleroot.pismo.database;

import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.jdbcclient.JDBCConnectOptions;
import io.vertx.jdbcclient.JDBCPool;
import io.vertx.sqlclient.Pool;
import io.vertx.sqlclient.PoolOptions;

public class Database {

    public static Pool create(Vertx vertx, JsonObject dbConfig) {
        PoolOptions poolOptions = new PoolOptions()
                .setMaxSize(dbConfig.getInteger("max_pool_size", 16));

        JDBCConnectOptions connectOptions = new JDBCConnectOptions().
                setJdbcUrl(dbConfig.getString("url"))
                .setUser(dbConfig.getString("user"))
                .setPassword(dbConfig.getString("password"));
        return JDBCPool.pool(
                vertx,
                connectOptions,
                poolOptions
        );
    }
}