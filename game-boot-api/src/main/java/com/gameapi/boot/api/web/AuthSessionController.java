package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiFields;
import com.gameapi.common.ApiMessages;
import com.gameapi.common.ApiResponse;
import com.gameapi.common.AuthHeaders;
import com.gameapi.common.HttpStatuses;
import com.gameapi.user.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login-required probe used to accept token checks.
 */
@RestController
public class AuthSessionController {

    private final UserAccountService userAccountService;

    public AuthSessionController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping("/api/auth/session")
    public ApiResponse<Map<String, Object>> session(HttpServletRequest request) {
        String header = request.getHeader(AuthHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(AuthHeaders.BEARER_PREFIX)) {
            throw new ApiException(ApiCodes.UNAUTHORIZED, ApiMessages.MISSING_TOKEN, HttpStatuses.UNAUTHORIZED);
        }
        long userId = userAccountService.validateToken(
                header.substring(AuthHeaders.BEARER_PREFIX.length()).trim());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put(ApiFields.USER_ID, userId);
        return ApiResponse.ok(data);
    }
}
