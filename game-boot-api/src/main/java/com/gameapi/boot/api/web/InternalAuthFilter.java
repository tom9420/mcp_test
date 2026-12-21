package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiMessages;
import com.gameapi.common.ApiResponse;
import com.gameapi.common.AuthHeaders;
import com.gameapi.common.HttpStatuses;
import com.gameapi.common.RequestPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Requires {@code X-Internal-Token} on normalized {@code /internal/**} paths.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + InternalAuthFilter.ORDER_OFFSET)
public class InternalAuthFilter extends OncePerRequestFilter {

    static final int ORDER_OFFSET = 5;

    private final JsonMapper jsonMapper;
    private final byte[] expectedToken;

    public InternalAuthFilter(JsonMapper jsonMapper,
            @Value("${game.internal.token:}") String expectedToken) {
        if (expectedToken == null || expectedToken.isBlank()) {
            throw new IllegalStateException("game.internal.token is required");
        }
        this.jsonMapper = jsonMapper;
        this.expectedToken = expectedToken.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = RequestPaths.normalize(request.getRequestURI());
        return !RequestPaths.matchesPrefix(path, RequestPaths.INTERNAL_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String provided = request.getHeader(AuthHeaders.INTERNAL_TOKEN);
        if (!tokenMatches(provided)) {
            response.setStatus(HttpStatuses.UNAUTHORIZED);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            jsonMapper.writeValue(response.getOutputStream(),
                    ApiResponse.error(ApiCodes.UNAUTHORIZED, ApiMessages.INVALID_INTERNAL_TOKEN));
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
