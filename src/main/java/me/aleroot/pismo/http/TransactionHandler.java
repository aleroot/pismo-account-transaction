package me.aleroot.pismo.http;

import io.vertx.core.http.HttpHeaders;
import io.vertx.core.json.Json;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.openapi.router.RouterBuilder;
import io.vertx.openapi.validation.ValidatedRequest;
import me.aleroot.pismo.domain.dto.CreateTransactionRequest;
import me.aleroot.pismo.domain.exception.ValidationException;
import me.aleroot.pismo.domain.service.TransactionService;

import static io.vertx.openapi.contract.MediaType.APPLICATION_JSON;

public record TransactionHandler(TransactionService transactionService) {

    public void create(RoutingContext ctx) {
        try {
            final ValidatedRequest validatedRequest = ctx.get(RouterBuilder.KEY_META_DATA_VALIDATED_REQUEST);
            final JsonObject bodyJson = validatedRequest.getBody().getJsonObject();
            final CreateTransactionRequest request = bodyJson.mapTo(CreateTransactionRequest.class);

            transactionService.createTransaction(request)
                    .onSuccess(transaction ->
                            ctx.response()
                                    .setStatusCode(201)
                                    .putHeader(HttpHeaders.CONTENT_TYPE, APPLICATION_JSON)
                                    .end(Json.encode(transaction))
                    )
                    .onFailure(ctx::fail);
        } catch (Exception e) {
            ctx.fail(new ValidationException("Invalid request body. " + e.getMessage()));
        }
    }
}