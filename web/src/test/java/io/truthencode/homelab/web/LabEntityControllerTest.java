package io.truthencode.homelab.web;

import tools.jackson.databind.ObjectMapper;
import io.truthencode.homelab.domain.AcquisitionState;
import io.truthencode.homelab.domain.EntityType;
import io.truthencode.homelab.domain.IdType;
import io.truthencode.homelab.domain.Identifiers;
import io.truthencode.homelab.domain.ImplementationState;
import io.truthencode.homelab.domain.LabEntity;
import io.truthencode.homelab.domain.LabEntityInput;
import io.truthencode.homelab.domain.PricingLink;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

@QuarkusTest
public class LabEntityControllerTest {
    @Inject
    ObjectMapper objectMapper;

    @Test
    public void testCreateAndRetrieveEntityWithPricingLinks() throws Exception {
        LabEntityInput input = new LabEntityInput(
            "Test NAS Server",
            EntityType.HARDWARE,
            "Storage",
            AcquisitionState.TO_PURCHASE,
            ImplementationState.IN_USE,
            "A test server with multiple pricing links",
            30,
            List.of("LAN"),
            List.of(),
            List.of(
                new Identifiers(IdType.IP4_ADDRESS, "192.168.30.10", 8080),
                new Identifiers(IdType.INTERNAL, "nas.lan")
            ),
            List.of(
                new PricingLink("https://www.amazon.com/item", "Amazon", new BigDecimal("399.99")),
                new PricingLink("https://www.newegg.com/item", "NewEgg", new BigDecimal("389.99")),
                new PricingLink("https://www.microcenter.com/item", "MicroCenter", new BigDecimal("379.50"))
            )
        );

        String responseBody = given()
            .contentType("application/json")
            .body(objectMapper.writeValueAsString(input))
            .when().post("/api/entities")
            .then()
            .statusCode(201)
            .body("id", org.hamcrest.Matchers.notNullValue())
            .body("name", equalTo("Test NAS Server"))
            .body("implementationState", equalTo("IN_USE"))
            .body("identifiers.size()", is(2))
            .body("identifiers[0].id", equalTo("IP4_ADDRESS"))
            .body("identifiers[0].name", equalTo("192.168.30.10"))
            .body("identifiers[0].port", is(8080))
            .body("identifiers[1].id", equalTo("INTERNAL"))
            .body("identifiers[1].name", equalTo("nas.lan"))
            .body("pricingLinks.size()", is(3))
            .body("pricingLinks[0].title", equalTo("Amazon"))
            .body("pricingLinks[0].price", is(399.99f))
            .body("pricingLinks[1].title", equalTo("NewEgg"))
            .body("pricingLinks[1].price", is(389.99f))
            .body("pricingLinks[2].title", equalTo("MicroCenter"))
            .body("pricingLinks[2].price", is(379.50f))
            .extract().asString();

        LabEntity created = objectMapper.readValue(responseBody, LabEntity.class);

        given().when().get("/api/entities/" + created.getId())
            .then().statusCode(200)
            .body("name", equalTo("Test NAS Server"))
            .body("identifiers.size()", is(2))
            .body("pricingLinks.size()", is(3));

        given().when().delete("/api/entities/" + created.getId()).then().statusCode(204);
    }

    @Test
    public void testCreateWithEmptyOrOptionalFields() throws Exception {
        LabEntityInput input = new LabEntityInput(
            "Minimal Pricing Entity",
            EntityType.HARDWARE,
            "Storage",
            AcquisitionState.TO_PURCHASE,
            ImplementationState.NOT_IMPLEMENTED,
            "",
            null,
            List.of(),
            List.of(),
            List.of(new Identifiers(IdType.MDNS, "minimal.local")),
            List.of(
                new PricingLink("https://example.com/no-title-no-price", null, null),
                new PricingLink("https://example.com/only-title", "AliExpress", null),
                new PricingLink("https://example.com/only-price", null, new BigDecimal("123.45"))
            )
        );

        String responseBody = given()
            .contentType("application/json")
            .body(objectMapper.writeValueAsString(input))
            .when().post("/api/entities")
            .then()
            .statusCode(201)
            .body("implementationState", equalTo("NOT_IMPLEMENTED"))
            .body("identifiers.size()", is(1))
            .body("identifiers[0].id", equalTo("MDNS"))
            .body("identifiers[0].name", equalTo("minimal.local"))
            .body("pricingLinks.size()", is(3))
            .body("pricingLinks[0].url", equalTo("https://example.com/no-title-no-price"))
            .body("pricingLinks[1].title", equalTo("AliExpress"))
            .body("pricingLinks[2].price", is(123.45f))
            .extract().asString();

        LabEntity created = objectMapper.readValue(responseBody, LabEntity.class);

        given().when().delete("/api/entities/" + created.getId()).then().statusCode(204);
    }
}
