package dev.homelab.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class DiscoveryControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void listsSupportedAndUnavailableDiscoveryMethods() throws Exception {
        mockMvc.perform(get("/api/discovery/methods"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value("MDNS"))
            .andExpect(jsonPath("$[0].supported").value(true))
            .andExpect(jsonPath("$[1].supported").value(false));
    }

    @Test
    public void discoveryRequiresExplicitScopeConfirmation() throws Exception {
        mockMvc.perform(post("/api/discovery/runs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"interfaceName":"eth0","address":"192.168.1.10","methods":["MDNS"],"scopeConfirmed":false}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(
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

        mockMvc.perform(post("/api/discovery/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.message").value(
                "Choose Create, Update, Ignore, or Defer for each finding."
            ));

        assertEquals(initialCount, entityCount());
    }

    private int entityCount() throws Exception {
        String response = mockMvc.perform(get("/api/entities"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).size();
    }
}
