package io.truthencode.homelab.persistence;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;
import io.truthencode.homelab.domain.IdType;
import io.truthencode.homelab.domain.Identifiers;

public class IdentifiersDeserializer extends ValueDeserializer<Identifiers> {
    @Override
    public Identifiers deserialize(JsonParser p, DeserializationContext ctxt) {
        JsonNode node = p.readValueAsTree();
        if (node instanceof StringNode stringNode) {
            return new Identifiers(IdType.IP4_ADDRESS, stringNode.asText(), null);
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
            Integer port = null;
            if (objectNode.hasNonNull("port")) {
                if (objectNode.get("port").isNumber()) {
                    port = objectNode.get("port").asInt();
                } else if (!objectNode.get("port").asText().isBlank()) {
                    try {
                        port = Integer.parseInt(objectNode.get("port").asText().trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            return new Identifiers(idType, name, port);
        }
        return new Identifiers(IdType.IP4_ADDRESS, null, null);
    }
}
