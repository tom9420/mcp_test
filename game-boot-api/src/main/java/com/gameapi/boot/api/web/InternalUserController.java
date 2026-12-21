package com.gameapi.boot.api.web;

import com.gameapi.common.ApiResponse;
import com.gameapi.user.UserAccountService;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal seed endpoints. Not a public registration API.
 */
@RestController
public class InternalUserController {

    private final UserAccountService userAccountService;

    public InternalUserController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @PostMapping("/internal/users")
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(userAccountService.createInternal(body.get("loginName"), body.get("password")));
    }

    @PostMapping("/internal/auth/token")
    public ApiResponse<Map<String, Object>> issue(@RequestBody Map<String, Object> body) {
        long userId = Long.parseLong(String.valueOf(body.get("userId")));
        Long ttl = null;
        if (body.get("ttlSeconds") != null) {
            ttl = Long.parseLong(String.valueOf(body.get("ttlSeconds")));
        }
        return ApiResponse.ok(userAccountService.issueToken(userId, ttl));
    }
}
