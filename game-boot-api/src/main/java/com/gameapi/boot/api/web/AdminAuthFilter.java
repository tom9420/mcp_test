package com.gameapi.boot.api.web;

import com.gameapi.admin.model.dto.AdminIdentityDTO;
import com.gameapi.admin.service.AdminAuthService;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.RequestPaths;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.model.dto.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/** 规范化后的 {@code /admin/**} 与 {@code /api/admin/**} 除登录外都要求后台 JWT。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + AdminAuthFilter.ORDER_OFFSET)
public class AdminAuthFilter extends OncePerRequestFilter {

    static final int ORDER_OFFSET = 8;

    /** 请求属性：当前后台身份。 */
    public static final String IDENTITY_ATTRIBUTE = "adminIdentity";

    private final JsonMapper jsonMapper;
    private final AdminAuthService adminAuthService;

    /**
     * 构造后台鉴权过滤器。
     *
     * @param jsonMapper JSON 写出器
     * @param adminAuthService 认证服务
     */
    public AdminAuthFilter(JsonMapper jsonMapper, AdminAuthService adminAuthService) {
        this.jsonMapper = jsonMapper;
        this.adminAuthService = adminAuthService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = RequestPaths.normalize(request.getRequestURI());
        boolean adminPath = RequestPaths.matchesPrefix(path, RequestPaths.ADMIN_PREFIX)
                || RequestPaths.matchesPrefix(path, RequestPaths.API_ADMIN_PREFIX);
        return !adminPath || RequestPaths.ADMIN_LOGIN_PATH.equals(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            AdminIdentityDTO identity = adminAuthService.requireIdentity(readBearer(request));
            request.setAttribute(IDENTITY_ATTRIBUTE, identity);
            filterChain.doFilter(request, response);
        } catch (ApiException ex) {
            response.setStatus(ex.getHttpStatus());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            jsonMapper.writeValue(response.getOutputStream(), ApiResponse.error(ex.getCode(), ex.getMessage()));
        }
    }

    private static String readBearer(HttpServletRequest request) {
        String header = request.getHeader(AuthHeaders.AUTHORIZATION);
        if (!AuthHeaders.hasBearerPrefix(header)) {
            throw new ApiException(
                    ApiCodes.UNAUTHORIZED, ApiMessages.MISSING_TOKEN.text(), HttpStatus.UNAUTHORIZED.value());
        }
        return header.substring(AuthHeaders.BEARER_PREFIX.length()).trim();
    }
}
