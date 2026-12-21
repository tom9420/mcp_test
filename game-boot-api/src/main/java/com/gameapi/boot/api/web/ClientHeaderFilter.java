package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiResponse;
import com.gameapi.common.ClientHeaders;
import com.gameapi.common.HttpStatuses;
import com.gameapi.common.RequestPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Rejects C-end {@code /api/**} calls that omit required client headers.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + ClientHeaderFilter.ORDER_OFFSET)
public class ClientHeaderFilter extends OncePerRequestFilter {

    static final int ORDER_OFFSET = 10;

    private static final String MISSING_HEADER_MESSAGE =
            "X-Client-Platform, X-App-Version and X-Device-Id are required";
    private static final String INVALID_PLATFORM_MESSAGE =
            "X-Client-Platform must be h5, android or ios";

    private final JsonMapper jsonMapper;

    public ClientHeaderFilter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = RequestPaths.normalize(request.getRequestURI());
        return !RequestPaths.matchesPrefix(path, RequestPaths.API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String platform = request.getHeader(ClientHeaders.PLATFORM);
        String appVersion = request.getHeader(ClientHeaders.APP_VERSION);
        String deviceId = request.getHeader(ClientHeaders.DEVICE_ID);
        if (isBlank(platform) || isBlank(appVersion) || isBlank(deviceId)) {
            write(response, HttpStatuses.BAD_REQUEST, ApiCodes.MISSING_CLIENT_HEADER, MISSING_HEADER_MESSAGE);
            return;
        }
        if (!ClientHeaders.isAllowedPlatform(platform)) {
            write(response, HttpStatuses.BAD_REQUEST, ApiCodes.INVALID_PLATFORM, INVALID_PLATFORM_MESSAGE);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void write(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), ApiResponse.error(code, message));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
