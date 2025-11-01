package me.aleroot.pismo.http;

import io.vertx.core.Handler;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.core.json.Json;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.HttpException;
import io.vertx.openapi.validation.SchemaValidationException;
import me.aleroot.pismo.domain.dto.ErrorResponse;
import me.aleroot.pismo.domain.exception.NotFoundException;
import me.aleroot.pismo.domain.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static io.vertx.openapi.contract.MediaType.APPLICATION_JSON;

public class GlobalFailureHandler implements Handler<RoutingContext> {

    private static final Logger logger = LoggerFactory.getLogger(GlobalFailureHandler.class);

    @Override
    public void handle(RoutingContext ctx) {
        Throwable failure = ctx.failure();
        HttpServerResponse response = ctx.response()
                .putHeader(HttpHeaders.CONTENT_TYPE, APPLICATION_JSON);

        switch (failure) {
            case HttpException httpException -> {
                int statusCode = httpException.getStatusCode();
                String message = failure.getMessage() != null ? failure.getMessage() : "Bad Request";

                if (statusCode >= 500) {
                    logger.error("HTTP Error {}", statusCode, failure);
                } else {
                    logger.warn("HTTP Error {}: {}", statusCode, message, failure.getCause());
                }

                response.setStatusCode(statusCode)
                        .end(Json.encode(new ErrorResponse(message)));
            }
            case ValidationException validationException -> {
                logger.warn("Validation failed: {}", failure.getMessage());
                response.setStatusCode(400)
                        .end(Json.encode(new ErrorResponse(failure.getMessage())));
            }
            case NotFoundException notFoundException -> {
                logger.info("Resource not found: {}", failure.getMessage());
                response.setStatusCode(404)
                        .end(Json.encode(new ErrorResponse(failure.getMessage())));
            }
            case SchemaValidationException schemaValidationException -> {
                logger.warn("OpenAPI Schema Validation failed: {}", failure.getMessage());
                response.setStatusCode(400)
                        .end(Json.encode(new ErrorResponse(failure.getMessage())));
            }
            case null, default -> {
                logger.error("Internal Server Error", failure);
                response.setStatusCode(500)
                        .end(Json.encode(new ErrorResponse("An internal server error occurred.")));
            }
        }
    }
}