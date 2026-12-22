package com.gameapi.boot.api.web;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.service.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.HttpURLConnection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 统一解析 C 端 Bearer Token，避免 Controller 复制鉴权代码。 */
@Component
@RequiredArgsConstructor
public class BearerTokenResolver {

    private final UserAccountService userAccountService;

    /**
     * 从请求头解析并校验当前用户。
     *
     * @param request HTTP 请求
     * @return 用户 ID
     */
    public long requireUserId(HttpServletRequest request) {
        String header = request.getHeader(AuthHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(AuthHeaders.BEARER_PREFIX)) {
            throw new ApiException(
                    ApiCodes.UNAUTHORIZED, ApiMessages.MISSING_TOKEN.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
        }
        String token = header.substring(AuthHeaders.BEARER_PREFIX.length()).trim();
        return userAccountService.validateToken(token);
    }
}
