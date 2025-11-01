package me.aleroot.pismo.http;

import io.vertx.core.http.HttpHeaders;
import io.vertx.core.json.Json;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.openapi.router.RouterBuilder;
import io.vertx.openapi.validation.ValidatedRequest;
import me.aleroot.pismo.domain.dto.CreateAccountRequest;
import me.aleroot.pismo.domain.exception.ValidationException;
import me.aleroot.pismo.domain.service.AccountService;

import static io.vertx.openapi.contract.MediaType.APPLICATION_JSON;

public record AccountHandler(AccountService accountService) {

    public void create(RoutingContext ctx) {
        try {
            final ValidatedRequest validatedRequest = ctx.get(RouterBuilder.KEY_META_DATA_VALIDATED_REQUEST);
            final JsonObject bodyJson = validatedRequest.getBody().getJsonObject();
            final CreateAccountRequest request = bodyJson.mapTo(CreateAccountRequest.class);
            accountService.createAccount(request)
                    .onSuccess(account ->
                            ctx.response()
                                    .setStatusCode(201) // Created
                                    .putHeader(HttpHeaders.CONTENT_TYPE, APPLICATION_JSON)
                                    .end(Json.encode(account))
                    )
                    .onFailure(ctx::fail);
        } catch (Exception e) {
            ctx.fail(new ValidationException("Invalid request body. " + e.getMessage()));
        }
    }

    public void get(RoutingContext ctx) {
        try {
            final Long accountId = Long.parseLong(ctx.pathParam("accountId"));
            accountService.getAccount(accountId)
                    .onSuccess(account ->
                            ctx.response()
                                    .setStatusCode(200)
                                    .putHeader(HttpHeaders.CONTENT_TYPE, APPLICATION_JSON)
                                    .end(Json.encode(account))
                    )
                    .onFailure(ctx::fail);
        } catch (NumberFormatException e) {
            ctx.fail(new ValidationException("Invalid Account ID format. Must be a number."));
        }
    }
}