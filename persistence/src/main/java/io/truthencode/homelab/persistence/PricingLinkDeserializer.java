package io.truthencode.homelab.persistence;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.node.NumericNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;
import io.truthencode.homelab.domain.PricingLink;

import java.math.BigDecimal;

public class PricingLinkDeserializer extends ValueDeserializer<PricingLink> {
    @Override
    public PricingLink deserialize(JsonParser p, DeserializationContext ctxt) {
        JsonNode node = p.readValueAsTree();
        if (node instanceof StringNode stringNode) {
            return new PricingLink(stringNode.asText(), null, null);
        } else if (node instanceof ObjectNode objectNode) {
            String url = objectNode.has("url") ? objectNode.get("url").asText() : "";
            String title = objectNode.hasNonNull("title") && !objectNode.get("title").asText().isBlank()
                ? objectNode.get("title").asText().trim()
                : null;
            BigDecimal price = null;
            if (objectNode.hasNonNull("price")) {
                JsonNode priceNode = objectNode.get("price");
                if (priceNode instanceof NumericNode numericNode) {
                    price = new BigDecimal(numericNode.asText());
                } else if (priceNode instanceof StringNode textPriceNode) {
                    String clean = textPriceNode.asText().replace("$", "").trim();
                    if (!clean.isEmpty()) {
                        price = new BigDecimal(clean);
                    }
                }
            }
            return new PricingLink(url, title, price);
        }
        return new PricingLink("", null, null);
    }
}
