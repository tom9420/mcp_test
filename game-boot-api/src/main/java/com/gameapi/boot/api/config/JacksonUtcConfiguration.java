package com.gameapi.boot.api.config;

import java.util.TimeZone;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 将 Jackson 日期格式固定为 UTC+0。 */
@Configuration
public class JacksonUtcConfiguration {

    /**
     * 提供 UTC 时区定制器。
     *
     * @return Jackson 定制器
     */
    @Bean
    public JsonMapperBuilderCustomizer utcJsonMapperCustomizer() {
        return builder -> builder.defaultTimeZone(TimeZone.getTimeZone("UTC"));
    }
}
