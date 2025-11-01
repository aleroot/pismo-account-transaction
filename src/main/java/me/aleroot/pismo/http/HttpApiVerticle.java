package me.aleroot.pismo.http;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.openapi.router.RouterBuilder;
import io.vertx.openapi.contract.OpenAPIContract;
import me.aleroot.pismo.domain.service.AccountService;
import me.aleroot.pismo.domain.service.TransactionService;

public class HttpApiVerticle extends AbstractVerticle {

    private static final String OPENAPI_FILE = "openapi.yml";

    private final AccountService accountService;
    private final TransactionService transactionService;

    public HttpApiVerticle(AccountService accountService, TransactionService transactionService) {
        this.accountService = accountService;
        this.transactionService = transactionService;
    }

    @Override
    public void start(Promise<Void> startPromise) {
        final AccountHandler accountHandler = new AccountHandler(accountService);
        final TransactionHandler transactionHandler = new TransactionHandler(transactionService);
        final GlobalFailureHandler failureHandler = new GlobalFailureHandler();

        OpenAPIContract.from(vertx, OPENAPI_FILE)
                .onFailure(startPromise::fail)
                .onSuccess(contract -> {
                    try {
                        final RouterBuilder routerBuilder = RouterBuilder.create(vertx, contract);

                        // Mount handlers to their respective operationIds from openapi.yml
                        routerBuilder.getRoute("createAccount").addHandler(accountHandler::create);
                        routerBuilder.getRoute("getAccountById").addHandler(accountHandler::get);
                        routerBuilder.getRoute("createTransaction").addHandler(transactionHandler::create);

                        // Build the main router
                        final Router router = routerBuilder.createRouter();
                        router.route().failureHandler(failureHandler);

                        // Start Server
                        int port = config().getJsonObject("http", new JsonObject()).getInteger("port", 8080);
                        vertx.createHttpServer()
                                .requestHandler(router)
                                .listen(port)
                                .onSuccess(server -> {
                                    vertx.sharedData().getLocalMap("server-info").put("http.port", server.actualPort());
                                    System.out.println("HTTP server started on port " + server.actualPort());
                                    startPromise.complete();
                                })
                                .onFailure(startPromise::fail);
                    } catch (Exception e) {
                        startPromise.fail(e);
                    }
                });
    }
}