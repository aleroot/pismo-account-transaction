package me.aleroot.pismo;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import io.vertx.core.json.jackson.DatabindCodec;
import io.vertx.sqlclient.Pool;
import me.aleroot.pismo.config.Config;
import me.aleroot.pismo.database.DatabaseInitializer;
import me.aleroot.pismo.database.Database;
import me.aleroot.pismo.domain.repository.AccountRepository;
import me.aleroot.pismo.domain.repository.OperationTypeRepository;
import me.aleroot.pismo.domain.repository.TransactionRepository;
import me.aleroot.pismo.domain.service.AccountService;
import me.aleroot.pismo.domain.service.TransactionService;
import me.aleroot.pismo.http.HttpApiVerticle;

public class MainVerticle extends AbstractVerticle {

    @Override
    public void start(Promise<Void> startPromise) {
        DatabindCodec.mapper().registerModule(new JavaTimeModule());
        DatabindCodec.mapper().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        Config.load(vertx)
                .compose(config -> {
                    // Initialize the database
                    final Pool dbPool = Database.create(vertx, config.getJsonObject("db"));
                    return DatabaseInitializer.run(vertx, dbPool)
                            .map(v -> {
                                // Database is ready, create services
                                final AccountRepository accountRepository = new AccountRepository(dbPool);
                                final OperationTypeRepository operationTypeRepository = new OperationTypeRepository();
                                final TransactionRepository transactionRepository = new TransactionRepository(dbPool);
                                final AccountService accountService = new AccountService(accountRepository);
                                final TransactionService transactionService = new TransactionService(accountRepository, operationTypeRepository, transactionRepository);
                                return new StartupModules(config, accountService, transactionService);
                            });
                })
                .compose(modules -> {
                    final HttpApiVerticle httpApiVerticle = new HttpApiVerticle(modules.accountService, modules.transactionService);
                    final DeploymentOptions options = new DeploymentOptions().setConfig(modules.config);

                    return vertx.deployVerticle(httpApiVerticle, options).mapEmpty();
                })
                .onSuccess(id -> startPromise.complete())
                .onFailure(startPromise::fail);
    }

    /**
     * Helper record to pass modules between startup steps.
     */
    private record StartupModules(
            JsonObject config,
            AccountService accountService,
            TransactionService transactionService
    ) {
    }
}