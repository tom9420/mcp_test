package com.gameapi.boot.api.web;

import java.util.TimeZone;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Forces Jackson date formatting onto UTC+0.
 */
@Configuration
public class JacksonUtcConfiguration {

    @Bean
    public JsonMapperBuilderCustomizer utcJsonMapperCustomizer() {
        return builder -> builder.defaultTimeZone(TimeZone.getTimeZone("UTC"));
    }
}
