package io.truthencode.homelab.web;

import tools.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

@QuarkusTest
public class MigrationPlanControllerTest {
    @Inject
    ObjectMapper objectMapper;

    @Test
    public void createsAndPersistsAnIndependentMigrationPlan() throws Exception {
        String name = "Migration test " + UUID.randomUUID();
        String responseBody = given()
            .contentType("application/json")
            .body(objectMapper.writeValueAsString(new CreatePlanRequest(name, "Test snapshot")))
            .when().post("/api/migration-plans")
            .then()
            .statusCode(201)
            .body("name", equalTo(name))
            .body("description", equalTo("Test snapshot"))
            .body("status", equalTo("DRAFT"))
            .body("currentEntities.size()", is(10))
            .body("targetEntities.size()", is(0))
            .extract().asString();

        String id = objectMapper.readTree(responseBody).get("id").asText();
        given().when().get("/api/migration-plans/" + id)
            .then().statusCode(200)
            .body("id", equalTo(id))
            .body("currentEntities.size()", is(10));

        given().when().delete("/api/migration-plans/" + id).then().statusCode(204);
        given().when().get("/api/migration-plans/" + id)
            .then().statusCode(404)
            .body("message", equalTo("No migration plan exists with id '" + id + "'."));
    }

    private record CreatePlanRequest(String name, String description) {}
}
