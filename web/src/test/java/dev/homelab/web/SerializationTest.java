package dev.homelab.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.module.kotlin.KotlinModule;
import dev.homelab.domain.AcquisitionState;
import dev.homelab.domain.EntityType;
import dev.homelab.domain.ImplementationState;
import dev.homelab.domain.LabEntity;
import dev.homelab.domain.PricingLink;
import dev.homelab.persistence.JacksonConfig;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SerializationTest {

    @Test
    public void testSerializationAndDeserialization() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
            .registerModule(new KotlinModule.Builder().build())
            .registerModule(new JacksonConfig().pricingLinkJacksonModule());

        LabEntity entity = new LabEntity(
            "nas", "NAS", EntityType.HARDWARE, "Storage", AcquisitionState.TO_PURCHASE,
            ImplementationState.IN_USE,
            "Description", null, 30, List.of("LAN"), List.of(),
            List.of(
                new PricingLink("https://amazon.com", "Amazon", new BigDecimal("399.99")),
                new PricingLink("https://newegg.com", null, null)
            )
        );

        String json = mapper.writeValueAsString(entity);
        LabEntity deserialized = mapper.readValue(json, LabEntity.class);

        assertEquals(ImplementationState.IN_USE, deserialized.getImplementationState());
        assertEquals(2, deserialized.getPricingLinks().size());
        assertEquals("Amazon", deserialized.getPricingLinks().getFirst().getTitle());
        assertEquals(new BigDecimal("399.99"), deserialized.getPricingLinks().get(0).getPrice());
        assertEquals("https://amazon.com", deserialized.getPricingLinks().get(0).getUrl());
        assertNull(deserialized.getPricingLinks().get(1).getTitle());
        assertNull(deserialized.getPricingLinks().get(1).getPrice());
    }

    @Test
    public void testLegacyStringPricingLinksCompatibility() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
            .registerModule(new KotlinModule.Builder().build())
            .registerModule(new JacksonConfig().pricingLinkJacksonModule());

        String legacyJson = """
            {
                "id": "nas",
                "name": "NAS",
                "type": "HARDWARE",
                "role": "Storage",
                "acquisitionState": "TO_PURCHASE",
                "description": "Shared storage",
                "ipAddress": null,
                "vlan": 30,
                "requiredNetworkAccess": ["LAN"],
                "linksTo": [],
                "pricingLinks": ["https://example.com/nas"]
            }
            """;

        LabEntity entity = mapper.readValue(legacyJson, LabEntity.class);
        assertEquals(ImplementationState.NOT_IMPLEMENTED, entity.getImplementationState());
        assertEquals(1, entity.getPricingLinks().size());
        assertEquals("https://example.com/nas", entity.getPricingLinks().getFirst().getUrl());
    }
}
