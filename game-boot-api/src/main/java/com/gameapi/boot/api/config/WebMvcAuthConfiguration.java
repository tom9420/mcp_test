package com.gameapi.boot.api.config;

import com.gameapi.boot.api.web.CurrentUserIdArgumentResolver;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 注册当前用户参数解析器。 */
@Configuration
@RequiredArgsConstructor
public class WebMvcAuthConfiguration implements WebMvcConfigurer {

    /** 当前用户参数解析器。 */
    private final CurrentUserIdArgumentResolver currentUserIdArgumentResolver;

    /**
     * 注册自定义参数解析器。
     *
     * @param resolvers 解析器列表
     */
    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserIdArgumentResolver);
    }
}
