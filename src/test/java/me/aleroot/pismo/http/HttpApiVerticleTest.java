package me.aleroot.pismo.http;

import io.vertx.core.DeploymentOptions;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.core.buffer.Buffer;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import me.aleroot.pismo.MainVerticle;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(VertxExtension.class)
@DisplayName("HTTP API Integration Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HttpApiVerticleTest {

    private WebClient webClient;
    private String deploymentId;

    @BeforeEach
    void setUp(Vertx vertx, VertxTestContext testContext) {
        String dbUrl = "jdbc:h2:mem:pismo-test-" + UUID.randomUUID() + ";DATABASE_TO_UPPER=FALSE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";
        JsonObject testConfig = new JsonObject()
                .put("http", new JsonObject().put("port", 0)) // Use port 0 for random available port
                .put("db", new JsonObject()
                        .put("url", dbUrl)
                        .put("driver_class", "org.h2.Driver")
                        .put("user", "sa")
                        .put("password", "")
                        .put("max_pool_size", 4)
                );

        DeploymentOptions options = new DeploymentOptions().setConfig(testConfig);
        vertx.deployVerticle(new MainVerticle(), options)
                .onFailure(testContext::failNow)
                .onSuccess(id -> {
                    this.deploymentId = id;
                    Integer actualPort = (Integer) vertx.sharedData().getLocalMap("server-info").get("http.port");
                    if (actualPort == null) {
                        testContext.failNow("Could not retrieve server port from shared data");
                        return;
                    }

                    WebClientOptions clientOptions = new WebClientOptions()
                            .setDefaultHost("localhost")
                            .setDefaultPort(actualPort);
                    this.webClient = WebClient.create(vertx, clientOptions);

                    testContext.completeNow();
                });
    }

    @AfterEach
    void tearDown(Vertx vertx, VertxTestContext testContext) {
        if (webClient != null) {
            webClient.close();
        }
        if (deploymentId != null) {
            vertx.undeploy(deploymentId)
                    .onComplete(testContext.succeeding(v -> testContext.completeNow()));
        } else {
            testContext.completeNow();
        }
    }

    // Helper to create an account and return its ID
    private Future<Long> createAccount(String documentNumber) {
        JsonObject requestBody = new JsonObject().put("document_number", documentNumber);
        return webClient.post("/accounts")
                .sendJsonObject(requestBody)
                .map(response -> {
                    if (response.statusCode() != 201) {
                        throw new RuntimeException("Failed to create account: " + response.bodyAsString());
                    }
                    return response.bodyAsJsonObject().getLong("account_id");
                });
    }

    @Test
    @Order(1)
    @DisplayName("POST /accounts - should create account successfully")
    void shouldCreateAccountSuccessfully(VertxTestContext testContext) {
        JsonObject requestBody = new JsonObject().put("document_number", "12345678900");

        webClient.post("/accounts")
                .sendJsonObject(requestBody)
                .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(201, response.statusCode());
                    JsonObject body = response.bodyAsJsonObject();
                    assertNotNull(body.getLong("account_id"));
                    assertEquals("12345678900", body.getString("document_number"));
                    testContext.completeNow();
                })));
    }

    @Test
    @Order(2)
    @DisplayName("POST /accounts - should fail with 400 for missing document number")
    void shouldFailWithInvalidBody(VertxTestContext testContext) {
        JsonObject requestBody = new JsonObject().put("invalid_field", "123");

        webClient.post("/accounts")
                .sendJsonObject(requestBody)
                .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(400, response.statusCode());
                    String message = response.bodyAsJsonObject().getString("message");
                    assertNotNull(message);
                    testContext.completeNow();
                })));
    }

    @Test
    @Order(3)
    @DisplayName("POST /accounts - should fail with 400 for blank document number")
    void shouldFailWithBlankDocument(VertxTestContext testContext) {
        JsonObject requestBody = new JsonObject().put("document_number", "   ");

        webClient.post("/accounts")
                .sendJsonObject(requestBody)
                .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(400, response.statusCode());
                    assertEquals("Document number is required.", response.bodyAsJsonObject().getString("message"));
                    testContext.completeNow();
                })));
    }


    @Test
    @Order(4)
    @DisplayName("GET /accounts/:accountId - should get account successfully")
    void shouldGetAccountSuccessfully(Vertx vertx, VertxTestContext testContext) {
        createAccount("98765432100")
                .compose(accountId ->
                        webClient.get("/accounts/" + accountId)
                                .send()
                                .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                                    assertEquals(200, response.statusCode());
                                    JsonObject body = response.bodyAsJsonObject();
                                    assertEquals(accountId, body.getLong("account_id"));
                                    assertEquals("98765432100", body.getString("document_number"));
                                    testContext.completeNow();
                                })))
                )
                .onFailure(testContext::failNow);
    }

    @Test
    @Order(5)
    @DisplayName("GET /accounts/:accountId - should fail with 404 when account not found")
    void shouldFailWhenAccountNotFound(VertxTestContext testContext) {
        webClient.get("/accounts/99999")
                .send()
                .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(404, response.statusCode());
                    assertEquals("Account not found with ID: 99999", response.bodyAsJsonObject().getString("message"));
                    testContext.completeNow();
                })));
    }

    @Test
    @Order(6)
    @DisplayName("GET /accounts/:accountId - should fail with 400 for invalid ID format")
    void shouldFailWithInvalidIdFormat(VertxTestContext testContext) {
        webClient.get("/accounts/abc")
                .send()
                .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                    // This is caught by the OpenAPI router's schema validation
                    assertEquals(400, response.statusCode());
                    String message = response.bodyAsJsonObject().getString("message");
                    assertNotNull(message);
                    testContext.completeNow();
                })));
    }

    @Test
    @Order(7)
    @DisplayName("POST /transactions - should create PAYMENT (positive) transaction")
    void shouldCreatePaymentTransactionSuccessfully(VertxTestContext testContext) {
        createAccount("tx-test-acct-1")
                .compose(accountId -> {
                    JsonObject txRequest = new JsonObject()
                            .put("account_id", accountId)
                            .put("operation_type_id", 4) // 4 = PAYMENT
                            .put("amount", 123.45);

                    return webClient.post("/transactions")
                            .sendJsonObject(txRequest)
                            .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                                assertEquals(201, response.statusCode());
                                JsonObject body = response.bodyAsJsonObject();
                                assertNotNull(body.getLong("transaction_id"));
                                assertEquals(accountId, body.getLong("account_id"));
                                assertEquals(4, body.getInteger("operation_type_id"));
                                // Amount for PAYMENT (4) should be positive
                                assertEquals(123.45, body.getDouble("amount"));
                                testContext.completeNow();
                            })));
                })
                .onFailure(testContext::failNow);
    }

    @Test
    @Order(8)
    @DisplayName("POST /transactions - should create PURCHASE (negative) transaction")
    void shouldCreatePurchaseTransactionSuccessfully(VertxTestContext testContext) {
        createAccount("tx-test-acct-2")
                .compose(accountId -> {
                    JsonObject txRequest = new JsonObject()
                            .put("account_id", accountId)
                            .put("operation_type_id", 1) // 1 = PURCHASE
                            .put("amount", 50.75); // Input is positive

                    return webClient.post("/transactions")
                            .sendJsonObject(txRequest)
                            .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                                assertEquals(201, response.statusCode());
                                JsonObject body = response.bodyAsJsonObject();
                                assertNotNull(body.getLong("transaction_id"));
                                assertEquals(accountId, body.getLong("account_id"));
                                assertEquals(1, body.getInteger("operation_type_id"));
                                // Amount for PURCHASE (1) should be stored as negative
                                assertEquals(-50.75, body.getDouble("amount"));
                                testContext.completeNow();
                            })));
                })
                .onFailure(testContext::failNow);
    }

    @Test
    @Order(9)
    @DisplayName("POST /transactions - should fail with 400 when account not found")
    void shouldFailTransactionWhenAccountNotFound(VertxTestContext testContext) {
        JsonObject txRequest = new JsonObject()
                .put("account_id", 99999L) // Non-existent account
                .put("operation_type_id", 4)
                .put("amount", 100.00);

        webClient.post("/transactions")
                .sendJsonObject(txRequest)
                .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(400, response.statusCode());
                    assertEquals("Account not found with ID: 99999", response.bodyAsJsonObject().getString("message"));
                    testContext.completeNow();
                })));
    }

    @Test
    @Order(10)
    @DisplayName("POST /transactions - should fail with 400 when operation type not found")
    void shouldFailTransactionWhenOperationTypeNotFound(VertxTestContext testContext) {
        createAccount("op-test-acct")
                .compose(accountId -> {
                    JsonObject txRequest = new JsonObject()
                            .put("account_id", accountId)
                            .put("operation_type_id", 99) // Non-existent operation type
                            .put("amount", 100.00);

                    return webClient.post("/transactions")
                            .sendJsonObject(txRequest)
                            .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                                assertEquals(400, response.statusCode());
                                assertEquals("Operation Type not found with ID: 99", response.bodyAsJsonObject().getString("message"));
                                testContext.completeNow();
                            })));
                })
                .onFailure(testContext::failNow);
    }

    @Test
    @Order(11)
    @DisplayName("POST /transactions - should fail with 400 when amount is negative")
    void shouldFailTransactionWhenAmountIsNegative(VertxTestContext testContext) {
        createAccount("neg-amt-acct")
                .compose(accountId -> {
                    JsonObject txRequest = new JsonObject()
                            .put("account_id", accountId)
                            .put("operation_type_id", 4)
                            .put("amount", -100.00); // Negative amount is invalid

                    return webClient.post("/transactions")
                            .sendJsonObject(txRequest)
                            .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                                assertEquals(400, response.statusCode());
                                assertEquals("Amount must be a positive value.", response.bodyAsJsonObject().getString("message"));
                                testContext.completeNow();
                            })));
                })
                .onFailure(testContext::failNow);
    }

    @Test
    @Order(12)
    @DisplayName("POST /transactions - should fail with 400 when amount is zero")
    void shouldFailTransactionWhenAmountIsZero(VertxTestContext testContext) {
        createAccount("zero-amt-acct")
                .compose(accountId -> {
                    JsonObject txRequest = new JsonObject()
                            .put("account_id", accountId)
                            .put("operation_type_id", 4)
                            .put("amount", 0.00); // Zero amount is invalid

                    return webClient.post("/transactions")
                            .sendJsonObject(txRequest)
                            .onComplete(testContext.succeeding(response -> testContext.verify(() -> {
                                assertEquals(400, response.statusCode());
                                assertEquals("Amount must be a positive value.", response.bodyAsJsonObject().getString("message"));
                                testContext.completeNow();
                            })));
                })
                .onFailure(testContext::failNow);
    }
}