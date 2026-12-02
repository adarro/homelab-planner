package io.truthencode.homelab.web;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

@QuarkusTest
public class DiscoveryControllerTest {
    @Test
    public void listsSupportedAndUnavailableDiscoveryMethods() {
        given()
            .when().get("/api/discovery/methods")
            .then()
            .statusCode(200)
            .body("[0].id", equalTo("MDNS"))
            .body("[0].supported", is(true))
            .body("[1].supported", is(false));
    }

    @Test
    public void discoveryRequiresExplicitScopeConfirmation() {
        given()
            .contentType("application/json")
            .body("""
                {"interfaceName":"eth0","address":"192.168.1.10","methods":["MDNS"],"scopeConfirmed":false}
                """)
            .when().post("/api/discovery/runs")
            .then()
            .statusCode(400)
            .body("message", equalTo(
                "Confirm that you are authorized to discover the selected local interface."
            ));
    }

    @Test
    public void discoveryApplyRollsBackEarlierChangesWhenAnyDecisionIsInvalid() throws Exception {
        String finding = """
            {
              "name":"transaction-candidate",
              "serviceName":"transaction-candidate",
              "serviceType":"_http._tcp.local.",
              "hostName":"transaction-candidate.local.",
              "addresses":["192.168.10.25"],
              "hardwareAddresses":[],
              "port":80,
              "properties":{},
              "observedAt":"2026-01-01T00:00:00Z",
              "matchStatus":"NONE",
              "networkAssociationStatus":"NONE"
            }
            """;
        String body = """
            [
              {"action":"CREATE","finding":%s,"name":"Temporary discovery candidate","type":"HARDWARE"},
              {"action":"INVALID","finding":%s}
            ]
            """.formatted(finding, finding);
        int initialCount = entityCount();

        given()
            .contentType("application/json")
            .body(body)
            .when().post("/api/discovery/apply")
            .then()
            .statusCode(400)
            .body("message", equalTo("Choose Create, Update, Ignore, or Defer for each finding."));

        org.junit.jupiter.api.Assertions.assertEquals(initialCount, entityCount());
    }

    private int entityCount() {
        return given()
            .when().get("/api/entities")
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("$")
            .size();
    }
}
