package dev.homelab.web;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.module.kotlin.KotlinModule;
import dev.homelab.domain.AcquisitionState;
import dev.homelab.domain.EntityType;
import dev.homelab.domain.IdType;
import dev.homelab.domain.Identifiers;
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
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .registerModule(new KotlinModule.Builder().build())
            .registerModule(new JacksonConfig().pricingLinkJacksonModule());

        LabEntity entity = new LabEntity(
            "nas", "NAS", EntityType.HARDWARE, "Storage", AcquisitionState.TO_PURCHASE,
            ImplementationState.IN_USE,
            "Description", 30, List.of("LAN"), List.of(),
            List.of(
                new Identifiers(IdType.IP4_ADDRESS, "192.168.30.10", 8080),
                new Identifiers(IdType.INTERNAL, "nas.local")
            ),
            List.of(
                new PricingLink("https://amazon.com", "Amazon", new BigDecimal("399.99")),
                new PricingLink("https://newegg.com", null, null)
            )
        );

        String json = mapper.writeValueAsString(entity);
        LabEntity deserialized = mapper.readValue(json, LabEntity.class);

        assertEquals(ImplementationState.IN_USE, deserialized.getImplementationState());
        assertEquals(2, deserialized.getIdentifiers().size());
        assertEquals(IdType.IP4_ADDRESS, deserialized.getIdentifiers().getFirst().getId());
        assertEquals("192.168.30.10", deserialized.getIdentifiers().get(0).getName());
        assertEquals(8080, deserialized.getIdentifiers().get(0).getPort());
        assertEquals(IdType.INTERNAL, deserialized.getIdentifiers().get(1).getId());
        assertEquals("nas.local", deserialized.getIdentifiers().get(1).getName());
        assertNull(deserialized.getIdentifiers().get(1).getPort());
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
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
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
        assertTrue(entity.getSubnets().isEmpty());
        assertEquals(1, entity.getPricingLinks().size());
        assertEquals("https://example.com/nas", entity.getPricingLinks().getFirst().getUrl());
    }

    @Test
    public void testLegacyStringIdentifiersCompatibility() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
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
                "vlan": 30,
                "requiredNetworkAccess": ["LAN"],
                "linksTo": [],
                "identifiers": ["192.168.1.50"],
                "pricingLinks": ["https://example.com/nas"]
            }
            """;

        LabEntity entity = mapper.readValue(legacyJson, LabEntity.class);
        assertTrue(entity.getSubnets().isEmpty());
        assertEquals(1, entity.getIdentifiers().size());
        assertEquals(IdType.IP4_ADDRESS, entity.getIdentifiers().getFirst().getId());
        assertEquals("192.168.1.50", entity.getIdentifiers().getFirst().getName());
    }
}
