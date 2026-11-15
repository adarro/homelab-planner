package dev.homelab.persistence;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.TreeNode;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import dev.homelab.domain.IdType;
import dev.homelab.domain.Identifiers;

import java.io.IOException;

public class IdentifiersDeserializer extends JsonDeserializer<Identifiers> {
    @Override
    public Identifiers deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        TreeNode node = p.getCodec().readTree(p);
        if (node instanceof TextNode textNode) {
            return new Identifiers(IdType.IP4_ADDRESS, textNode.asText());
        } else if (node instanceof ObjectNode objectNode) {
            IdType idType = IdType.IP4_ADDRESS;
            if (objectNode.hasNonNull("id")) {
                try {
                    idType = IdType.valueOf(objectNode.get("id").asText().trim());
                } catch (IllegalArgumentException ignored) {
                }
            }
            String name = objectNode.hasNonNull("name") && !objectNode.get("name").asText().isBlank()
                ? objectNode.get("name").asText().trim()
                : null;
            return new Identifiers(idType, name);
        }
        return new Identifiers(IdType.IP4_ADDRESS, null);
    }
}
