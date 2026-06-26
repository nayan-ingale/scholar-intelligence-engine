package com.leap.sdi.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Jackson configuration — registers the JavaTimeModule so java.time types
 * (LocalDate / Instant) serialise as ISO-8601 strings rather than numeric arrays, and disables
 * fail-on-unknown-properties so AI-gateway responses with extra keys parse tolerantly (paired with
 * {@code @JsonIgnoreProperties} on the structured-output records).
 */
@Configuration
public class JacksonConfig {

    @Bean
    Jackson2ObjectMapperBuilderCustomizer javaTimeCustomizer() {
        return builder -> {
            builder.modules(new JavaTimeModule());
            builder.featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            builder.featuresToDisable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
            // AI-gateway tolerance: the model emits enum values in arbitrary case and occasional
            // synonyms — accept case-insensitively and map an unknown constant to null rather than
            // failing the whole structured-output parse. (ConcernLevel has an explicit lenient
            // @JsonCreator for MED/MEDIUM; this is the safety net for the rest.)
            builder.featuresToEnable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS);
            builder.featuresToEnable(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL);
        };
    }
}
