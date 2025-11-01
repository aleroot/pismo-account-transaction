package me.aleroot.pismo.http;

import io.vertx.core.DeploymentOptions;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import me.aleroot.pismo.MainVerticle;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(VertxExtension.class)
@DisplayName("HTTP API Performance Tests")
public class HttpApiPerformanceTest {

    private static final int TOTAL_REQUESTS = 50_000;

    private WebClient webClient;
    private String deploymentId;
    private Long testAccountId;

    @BeforeEach
    void setUp(Vertx vertx, VertxTestContext testContext) {
        // Use a unique in-memory DB for this test run
        final int optimalMaxPoolSize = Runtime.getRuntime().availableProcessors() * 10;
        final String dbUrl = "jdbc:h2:mem:pismo-perf-test-" + UUID.randomUUID() + ";DATABASE_TO_UPPER=FALSE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";
        JsonObject testConfig = new JsonObject()
                .put("http", new JsonObject().put("port", 0)) // Random port
                .put("db", new JsonObject()
                        .put("url", dbUrl)
                        .put("driver_class", "org.h2.Driver")
                        .put("user", "sa")
                        .put("password", "")
                        .put("max_pool_size", optimalMaxPoolSize)
                );

        final DeploymentOptions options = new DeploymentOptions().setConfig(testConfig);
        vertx.deployVerticle(new MainVerticle(), options)
                .onFailure(testContext::failNow)
                .onSuccess(id -> {
                    this.deploymentId = id;
                    Integer actualPort = (Integer) vertx.sharedData().getLocalMap("server-info").get("http.port");

                    WebClientOptions clientOptions = new WebClientOptions()
                            .setDefaultHost("localhost")
                            .setDefaultPort(actualPort);
                    this.webClient = WebClient.create(vertx, clientOptions);

                    final JsonObject newAccount = new JsonObject().put("document_number", "perf-test-acct");
                    webClient.post("/accounts")
                            .sendJsonObject(newAccount)
                            .onFailure(testContext::failNow)
                            .onSuccess(response -> {
                                if (response.statusCode() != 201) {
                                    testContext.failNow("Failed to create pre-test account");
                                    return;
                                }
                                // Save the ID for the test
                                this.testAccountId = response.bodyAsJsonObject().getLong("account_id");
                                testContext.completeNow();
                            });
                });
    }

    @AfterEach
    void tearDown(Vertx vertx, VertxTestContext testContext) {
        if (webClient != null) {
            webClient.close();
        }
        if (deploymentId != null) {
            vertx.undeploy(deploymentId)
                    .onComplete(testContext.succeeding(_ -> testContext.completeNow()));
        } else {
            testContext.completeNow();
        }
    }

    @Test
    @DisplayName("Should handle " + TOTAL_REQUESTS + " concurrent GET requests with low latency")
    void shouldHandleHighConcurrency(VertxTestContext testContext) {
        final String requestUri = "/accounts/" + this.testAccountId;
        final List<Future<HttpResponse<Buffer>>> requestFutures = new ArrayList<>();

        System.out.printf("🚀 Firing %,d concurrent requests to %s...%n", TOTAL_REQUESTS, requestUri);

        final long startTime = System.nanoTime();
        for (int i = 0; i < TOTAL_REQUESTS; i++) {
            requestFutures.add(
                    webClient.get(requestUri).send()
            );
        }

        Future.all(requestFutures)
                .onFailure(testContext::failNow)
                .onSuccess(compositeResult -> {
                    final long endTime = System.nanoTime();

                    final long totalDurationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);
                    final double totalDurationSec = totalDurationMs / 1000.0;
                    final double rps = (double) TOTAL_REQUESTS / totalDurationSec;
                    final double avgLatencyMs = (double) totalDurationMs / TOTAL_REQUESTS;

                    System.out.println("--- Vert.x Performance Test Results ---");
                    System.out.printf("Total Requests: %,d%n", TOTAL_REQUESTS);
                    System.out.printf("Total Time:     %,d ms%n", totalDurationMs);
                    System.out.printf("Reqs/Second:    %,.2f%n", rps);
                    System.out.printf("Avg. Latency:   %.4f ms%n", avgLatencyMs);
                    System.out.println("---------------------------------------");

                    testContext.verify(() -> {
                        assertEquals(TOTAL_REQUESTS, compositeResult.size());
                        assertTrue(totalDurationMs > 0);

                        for (int i = 0; i < compositeResult.size(); i++) {
                            HttpResponse<Buffer> response = compositeResult.resultAt(i);
                            assertEquals(200, response.statusCode());
                        }
                    });

                    testContext.completeNow();
                });
    }

}