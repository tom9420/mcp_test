package com.gameapi.boot.api.web;

import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.constant.RequestPaths;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.model.dto.ApiResponse;
import com.gameapi.user.constant.LoginLimits;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/** 拒绝缺少必填客户端头的 C 端 {@code /api/**} 请求。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + ClientHeaderFilter.ORDER_OFFSET)
@RequiredArgsConstructor
public class ClientHeaderFilter extends OncePerRequestFilter {

    /** 相对最高优先级的顺序偏移。 */
    static final int ORDER_OFFSET = 10;

    /** JSON 写出器。 */
    private final JsonMapper jsonMapper;

    /**
     * 非 C 端路径跳过本过滤器。
     *
     * @param request HTTP 请求
     * @return 应跳过时返回 true
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = RequestPaths.normalize(request.getRequestURI());
        return RequestPaths.matchesPrefix(path, RequestPaths.API_INTERNAL_PREFIX)
                || RequestPaths.matchesPrefix(path, RequestPaths.API_ADMIN_PREFIX)
                || !RequestPaths.matchesPrefix(path, RequestPaths.API_PREFIX);
    }

    /**
     * 校验客户端头。
     *
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param filterChain 过滤器链
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String platform = request.getHeader(ClientHeaders.PLATFORM);
        String appVersion = request.getHeader(ClientHeaders.APP_VERSION);
        String deviceId = request.getHeader(ClientHeaders.DEVICE_ID);
        if (isBlank(platform) || isBlank(appVersion) || isBlank(deviceId)) {
            writeError(
                    response,
                    HttpStatus.BAD_REQUEST,
                    ApiCodes.MISSING_CLIENT_HEADER,
                    ApiMessages.MISSING_CLIENT_HEADER.text());
            return;
        }
        if (LoginLimits.tooLong(deviceId, LoginLimits.DEVICE_ID_MAX_LENGTH)
                || LoginLimits.tooLong(platform, LoginLimits.PLATFORM_MAX_LENGTH)) {
            writeError(response, HttpStatus.BAD_REQUEST, ApiCodes.BAD_REQUEST, ApiMessages.BAD_REQUEST.text());
            return;
        }
        if (!ClientHeaders.isAllowedPlatform(platform)) {
            writeError(
                    response, HttpStatus.BAD_REQUEST, ApiCodes.INVALID_PLATFORM, ApiMessages.INVALID_PLATFORM.text());
            return;
        }
        filterChain.doFilter(request, response);
    }

    void writeError(HttpServletResponse response, HttpStatus status, ApiCodes code, String message) throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), ApiResponse.error(code, message));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
