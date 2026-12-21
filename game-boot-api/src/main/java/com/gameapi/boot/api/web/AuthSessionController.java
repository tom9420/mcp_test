package com.gameapi.boot.api.web;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiResponse;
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
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ApiException(ApiCodes.UNAUTHORIZED, "missing token", 401);
        }
        long userId = userAccountService.validateToken(header.substring("Bearer ".length()).trim());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", userId);
        return ApiResponse.ok(data);
    }
}
