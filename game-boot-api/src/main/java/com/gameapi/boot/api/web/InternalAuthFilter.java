package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiResponse;
import com.gameapi.common.AuthHeaders;
import com.gameapi.common.HttpStatuses;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Requires {@code X-Internal-Token} on {@code /internal/**}.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class InternalAuthFilter extends OncePerRequestFilter {

    private static final String INTERNAL_PREFIX = "/internal/";

    private final JsonMapper jsonMapper;
    private final String expectedToken;

    public InternalAuthFilter(JsonMapper jsonMapper,
            @Value("${game.internal.token:}") String expectedToken) {
        if (expectedToken == null || expectedToken.isBlank()) {
            throw new IllegalStateException("game.internal.token is required");
        }
        this.jsonMapper = jsonMapper;
        this.expectedToken = expectedToken;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith(INTERNAL_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String provided = request.getHeader(AuthHeaders.INTERNAL_TOKEN);
        if (provided == null || !expectedToken.equals(provided)) {
            response.setStatus(HttpStatuses.UNAUTHORIZED);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            jsonMapper.writeValue(response.getOutputStream(),
                    ApiResponse.error(ApiCodes.UNAUTHORIZED, "missing or invalid internal token"));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
