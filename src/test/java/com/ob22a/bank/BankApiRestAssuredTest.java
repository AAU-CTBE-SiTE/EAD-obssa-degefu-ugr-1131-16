package com.ob22a.bank;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@org.springframework.test.context.TestPropertySource(properties = {
        "grpc.server.enabled=false"
})
class BankApiRestAssuredTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    void listAccountsForOwnerA() {
        given()
                .header("X-User-Id", "USER-A")
                .header("X-Request-ID", "test-list-a")
        .when()
                .get("/v1/accounts")
        .then()
                .statusCode(200)
                .header("X-Request-ID", "test-list-a")
                .body("items.size()", greaterThanOrEqualTo(2));
    }

    @Test
    void userACannotReadUserBAccount_bola() {
        given()
                .header("X-User-Id", "USER-A")
        .when()
                .get("/v1/accounts/ACC-003")
        .then()
                .statusCode(404)
                .contentType(containsString("problem"));
    }

    @Test
    void createAccountReturns201AndLocation() {
        given()
                .header("X-User-Id", "USER-A")
                .contentType(ContentType.JSON)
                .body(Map.of("openingBalance", "10.00", "currency", "ETB"))
        .when()
                .post("/v1/accounts")
        .then()
                .statusCode(201)
                .header("Location", containsString("/v1/accounts/"))
                .body("balance", equalTo("10.00"));
    }

    @Test
    void validationErrorReturns400ProblemDetails() {
        given()
                .header("X-User-Id", "USER-A")
                .contentType(ContentType.JSON)
                .body(Map.of("openingBalance", "not-a-decimal", "currency", "ET"))
        .when()
                .post("/v1/accounts")
        .then()
                .statusCode(400)
                .body("title", equalTo("Validation Failed"));
    }

    @Test
    void transferInsufficientFundsReturns422() {
        given()
                .header("X-User-Id", "USER-A")
                .header("Idempotency-Key", "low-funds-" + UUID.randomUUID())
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "fromAccountId", "ACC-002",
                        "toAccountId", "ACC-003",
                        "amount", "99999.00",
                        "currency", "ETB"
                ))
        .when()
                .post("/v1/transfers")
        .then()
                .statusCode(422)
                .body("title", equalTo("Insufficient Funds"));
    }

    @Test
    void transferIdempotentReplayReturnsSameTransfer() {
        String key = "idem-" + UUID.randomUUID();
        Map<String, Object> body = Map.of(
                "fromAccountId", "ACC-001",
                "toAccountId", "ACC-003",
                "amount", "1.00",
                "currency", "ETB"
        );

        String firstId = given()
                .header("X-User-Id", "USER-A")
                .header("Idempotency-Key", key)
                .contentType(ContentType.JSON)
                .body(body)
        .when()
                .post("/v1/transfers")
        .then()
                .statusCode(201)
                .extract().path("id");

        given()
                .header("X-User-Id", "USER-A")
                .header("Idempotency-Key", key)
                .contentType(ContentType.JSON)
                .body(body)
        .when()
                .post("/v1/transfers")
        .then()
                .statusCode(201)
                .body("id", equalTo(firstId));
    }

    @Test
    void transferIdempotencyKeyWithDifferentBodyReturns422() {
        String key = "idem-diff-" + UUID.randomUUID();

        given()
                .header("X-User-Id", "USER-A")
                .header("Idempotency-Key", key)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "fromAccountId", "ACC-001",
                        "toAccountId", "ACC-003",
                        "amount", "1.00",
                        "currency", "ETB"
                ))
        .when()
                .post("/v1/transfers")
        .then()
                .statusCode(201);

        given()
                .header("X-User-Id", "USER-A")
                .header("Idempotency-Key", key)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "fromAccountId", "ACC-001",
                        "toAccountId", "ACC-003",
                        "amount", "2.00",
                        "currency", "ETB"
                ))
        .when()
                .post("/v1/transfers")
        .then()
                .statusCode(422)
                .body("title", equalTo("Idempotency Conflict"));
    }

    @Test
    void getAccountReturnsEtagAndPatchRequiresIfMatch() {
        String etag = given()
                .header("X-User-Id", "USER-A")
        .when()
                .get("/v1/accounts/ACC-002")
        .then()
                .statusCode(200)
                .header("ETag", notNullValue())
                .extract().header("ETag");

        given()
                .header("X-User-Id", "USER-A")
                .contentType(ContentType.JSON)
                .body(Map.of("balance", "251.00"))
        .when()
                .patch("/v1/accounts/ACC-002")
        .then()
                .statusCode(428);

        given()
                .header("X-User-Id", "USER-A")
                .header("If-Match", etag)
                .contentType(ContentType.JSON)
                .body(Map.of("balance", "251.00"))
        .when()
                .patch("/v1/accounts/ACC-002")
        .then()
                .statusCode(200)
                .body("balance", equalTo("251.00"));
    }

    @Test
    void staleIfMatchReturns412() {
        String etag = given()
                .header("X-User-Id", "USER-B")
        .when()
                .get("/v1/accounts/ACC-003")
        .then()
                .statusCode(200)
                .extract().header("ETag");

        given()
                .header("X-User-Id", "USER-B")
                .header("If-Match", etag)
                .contentType(ContentType.JSON)
                .body(Map.of("balance", "510.00"))
        .when()
                .patch("/v1/accounts/ACC-003")
        .then()
                .statusCode(200);

        given()
                .header("X-User-Id", "USER-B")
                .header("If-Match", etag)
                .contentType(ContentType.JSON)
                .body(Map.of("balance", "520.00"))
        .when()
                .patch("/v1/accounts/ACC-003")
        .then()
                .statusCode(412);
    }

    @Test
    void parallelIdempotentTransfersDebitOnce() throws Exception {
        String key = "parallel-" + UUID.randomUUID();
        Map<String, Object> body = Map.of(
                "fromAccountId", "ACC-001",
                "toAccountId", "ACC-003",
                "amount", "3.00",
                "currency", "ETB"
        );

        String balanceBefore = given()
                .header("X-User-Id", "USER-A")
                .get("/v1/accounts/ACC-001")
                .then().statusCode(200)
                .extract().path("balance");

        Callable<Integer> call = () -> given()
                .header("X-User-Id", "USER-A")
                .header("Idempotency-Key", key)
                .contentType(ContentType.JSON)
                .body(body)
                .post("/v1/transfers")
                .then()
                .extract().statusCode();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<Integer> f1 = pool.submit(call);
        Future<Integer> f2 = pool.submit(call);
        int s1 = f1.get();
        int s2 = f2.get();
        pool.shutdownNow();

        // One request completes the transfer; the peer either replays 201 or sees 409 in-progress.
        org.junit.jupiter.api.Assertions.assertTrue(s1 == 201 || s1 == 409);
        org.junit.jupiter.api.Assertions.assertTrue(s2 == 201 || s2 == 409);
        org.junit.jupiter.api.Assertions.assertTrue(s1 == 201 || s2 == 201);

        String balanceAfter = given()
                .header("X-User-Id", "USER-A")
                .get("/v1/accounts/ACC-001")
                .then().statusCode(200)
                .extract().path("balance");

        // Exactly one 3.00 debit relative to the captured before balance.
        java.math.BigDecimal before = new java.math.BigDecimal(balanceBefore);
        java.math.BigDecimal after = new java.math.BigDecimal(balanceAfter);
        org.junit.jupiter.api.Assertions.assertEquals(
                0, before.subtract(after).compareTo(new java.math.BigDecimal("3.00")));
    }

    @Test
    void openApiDocsArePublished() {
        given()
        .when()
                .get("/v3/api-docs")
        .then()
                .statusCode(200)
                .body("openapi", notNullValue())
                .body("paths.'/v1/accounts'", notNullValue());
    }
}
