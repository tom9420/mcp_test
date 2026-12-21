package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiMessages;
import com.gameapi.common.ApiResponse;
import com.gameapi.common.AuthHeaders;
import com.gameapi.common.RequestPaths;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/** 对规范化后的 {@code /internal/**} 路径要求 {@code X-Internal-Token}。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + InternalAuthFilter.ORDER_OFFSET)
@RequiredArgsConstructor
public class InternalAuthFilter extends OncePerRequestFilter {

    /** 相对最高优先级的顺序偏移。 */
    static final int ORDER_OFFSET = 5;

    /** JSON 写出器。 */
    private final JsonMapper jsonMapper;

    /** 配置中的内部 Token。 */
    @Value("${game.internal.token:}")
    private String configuredToken;

    /** 期望的内部 Token 字节。 */
    private byte[] expectedToken;

    /**
     * 启动时校验内部 Token 已配置。
     */
    @PostConstruct
    void initExpectedToken() {
        if (configuredToken == null || configuredToken.isBlank()) {
            throw new IllegalStateException("game.internal.token is required");
        }
        this.expectedToken = configuredToken.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 非内部路径跳过本过滤器。
     *
     * @param request HTTP 请求
     * @return 应跳过时返回 true
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = RequestPaths.normalize(request.getRequestURI());
        return !RequestPaths.matchesPrefix(path, RequestPaths.INTERNAL_PREFIX);
    }

    /**
     * 校验内部 Token。
     *
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param filterChain 过滤器链
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String provided = request.getHeader(AuthHeaders.INTERNAL_TOKEN);
        if (!tokenMatches(provided)) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            jsonMapper.writeValue(
                    response.getOutputStream(),
                    ApiResponse.error(ApiCodes.UNAUTHORIZED, ApiMessages.INVALID_INTERNAL_TOKEN.text()));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean tokenMatches(String provided) {
        if (provided == null) {
            return false;
        }
        byte[] actual = provided.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedToken, actual);
    }
}
