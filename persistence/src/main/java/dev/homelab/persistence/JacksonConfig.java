package dev.homelab.persistence;

import tools.jackson.databind.module.SimpleModule;
import dev.homelab.domain.Identifiers;
import dev.homelab.domain.PricingLink;

public final class JacksonConfig {
    private JacksonConfig() {}

    public static SimpleModule module() {
        SimpleModule module = new SimpleModule("HomelabModule");
        module.addDeserializer(PricingLink.class, new PricingLinkDeserializer());
        module.addDeserializer(Identifiers.class, new IdentifiersDeserializer());
        return module;
    }
}
