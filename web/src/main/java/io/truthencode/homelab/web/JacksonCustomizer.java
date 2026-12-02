package io.truthencode.homelab.web;

import io.truthencode.homelab.persistence.JacksonConfig;
import io.quarkus.jackson.JsonMapperBuilderCustomizer;
import jakarta.inject.Singleton;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.module.kotlin.KotlinModule;

@Singleton
public class JacksonCustomizer implements JsonMapperBuilderCustomizer {
    @Override
    public void customize(JsonMapper.Builder builder) {
        builder.addModule(new KotlinModule.Builder().build());
        builder.addModule(JacksonConfig.module());
    }
}
