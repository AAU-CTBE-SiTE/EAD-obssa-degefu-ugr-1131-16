package com.ob22a.bank;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = "app.graphql.max-depth=2")
class GraphQlDepthTest {

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    void tooDeepQueryIsRejected() {
        String query = """
                query {
                  me {
                    accounts {
                      transactions {
                        amount
                      }
                    }
                  }
                }
                """;

        given()
                .header("X-User-Id", "USER-A")
                .contentType(ContentType.JSON)
                .body(Map.of("query", query))
        .when()
                .post("/graphql")
        .then()
                .statusCode(200)
                .body("errors", not(empty()));
    }

    @Test
    void shallowQueryWithinDepthLimitWorks() {
        String query = """
                query {
                  me {
                    name
                  }
                }
                """;

        given()
                .header("X-User-Id", "USER-A")
                .contentType(ContentType.JSON)
                .body(Map.of("query", query))
        .when()
                .post("/graphql")
        .then()
                .statusCode(200)
                .body("data.me.name", equalTo("Alice Owner"));
    }
}
