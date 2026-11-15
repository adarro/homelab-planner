package dev.homelab.persistence;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.TreeNode;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.node.NumericNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import dev.homelab.domain.PricingLink;

import java.io.IOException;
import java.math.BigDecimal;

public class PricingLinkDeserializer extends JsonDeserializer<PricingLink> {
    @Override
    public PricingLink deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        TreeNode node = p.getCodec().readTree(p);
        if (node instanceof TextNode textNode) {
            return new PricingLink(textNode.asText(), null, null);
        } else if (node instanceof ObjectNode objectNode) {
            String url = objectNode.has("url") ? objectNode.get("url").asText() : "";
            String title = objectNode.hasNonNull("title") && !objectNode.get("title").asText().isBlank()
                ? objectNode.get("title").asText().trim()
                : null;
            BigDecimal price = null;
            if (objectNode.hasNonNull("price")) {
                TreeNode priceNode = objectNode.get("price");
                if (priceNode instanceof NumericNode numericNode) {
                    price = new BigDecimal(numericNode.asText());
                } else if (priceNode instanceof TextNode textPriceNode) {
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
