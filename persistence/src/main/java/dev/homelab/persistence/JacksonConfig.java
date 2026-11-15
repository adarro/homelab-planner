package dev.homelab.persistence;

import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.module.SimpleModule;
import dev.homelab.domain.Identifiers;
import dev.homelab.domain.PricingLink;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {
    @Bean
    public Module pricingLinkJacksonModule() {
        SimpleModule module = new SimpleModule("HomelabModule");
        module.addDeserializer(PricingLink.class, new PricingLinkDeserializer());
        module.addDeserializer(Identifiers.class, new IdentifiersDeserializer());
        return module;
    }
}
