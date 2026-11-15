package dev.homelab.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.homelab.domain.AcquisitionState;
import dev.homelab.domain.EntityType;
import dev.homelab.domain.IdType;
import dev.homelab.domain.Identifiers;
import dev.homelab.domain.ImplementationState;
import dev.homelab.domain.LabEntity;
import dev.homelab.domain.LabEntityInput;
import dev.homelab.domain.PricingLink;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class LabEntityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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

        String responseBody = mockMvc.perform(post("/api/entities")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.name").value("Test NAS Server"))
            .andExpect(jsonPath("$.implementationState").value("IN_USE"))
            .andExpect(jsonPath("$.identifiers").isArray())
            .andExpect(jsonPath("$.identifiers.length()").value(2))
            .andExpect(jsonPath("$.identifiers[0].id").value("IP4_ADDRESS"))
            .andExpect(jsonPath("$.identifiers[0].name").value("192.168.30.10"))
            .andExpect(jsonPath("$.identifiers[0].port").value(8080))
            .andExpect(jsonPath("$.identifiers[1].id").value("INTERNAL"))
            .andExpect(jsonPath("$.identifiers[1].name").value("nas.lan"))
            .andExpect(jsonPath("$.identifiers[1].port").doesNotExist())
            .andExpect(jsonPath("$.pricingLinks").isArray())
            .andExpect(jsonPath("$.pricingLinks.length()").value(3))
            .andExpect(jsonPath("$.pricingLinks[0].title").value("Amazon"))
            .andExpect(jsonPath("$.pricingLinks[0].price").value(399.99))
            .andExpect(jsonPath("$.pricingLinks[1].title").value("NewEgg"))
            .andExpect(jsonPath("$.pricingLinks[1].price").value(389.99))
            .andExpect(jsonPath("$.pricingLinks[2].title").value("MicroCenter"))
            .andExpect(jsonPath("$.pricingLinks[2].price").value(379.50))
            .andReturn().getResponse().getContentAsString();

        LabEntity created = objectMapper.readValue(responseBody, LabEntity.class);

        mockMvc.perform(get("/api/entities/" + created.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Test NAS Server"))
            .andExpect(jsonPath("$.identifiers.length()").value(2))
            .andExpect(jsonPath("$.pricingLinks.length()").value(3));

        // Clean up
        mockMvc.perform(delete("/api/entities/" + created.getId()))
            .andExpect(status().isNoContent());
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

        String responseBody = mockMvc.perform(post("/api/entities")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.implementationState").value("NOT_IMPLEMENTED"))
            .andExpect(jsonPath("$.identifiers.length()").value(1))
            .andExpect(jsonPath("$.identifiers[0].id").value("MDNS"))
            .andExpect(jsonPath("$.identifiers[0].name").value("minimal.local"))
            .andExpect(jsonPath("$.pricingLinks.length()").value(3))
            .andExpect(jsonPath("$.pricingLinks[0].url").value("https://example.com/no-title-no-price"))
            .andExpect(jsonPath("$.pricingLinks[1].title").value("AliExpress"))
            .andExpect(jsonPath("$.pricingLinks[2].price").value(123.45))
            .andReturn().getResponse().getContentAsString();

        LabEntity created = objectMapper.readValue(responseBody, LabEntity.class);

        mockMvc.perform(delete("/api/entities/" + created.getId()))
            .andExpect(status().isNoContent());
    }
}
