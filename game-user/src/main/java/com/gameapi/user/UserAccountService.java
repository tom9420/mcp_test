package com.gameapi.user;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Internal user creation and token issue/validate. Full registration is out of this task.
 */
public class UserAccountService {

    private final UserStore userStore;
    private final PasswordHasher passwordHasher;
    private final AccessTokenService accessTokenService;

    public UserAccountService(UserStore userStore, PasswordHasher passwordHasher,
            AccessTokenService accessTokenService) {
        this.userStore = userStore;
        this.passwordHasher = passwordHasher;
        this.accessTokenService = accessTokenService;
    }

    public Map<String, Object> createInternal(String loginName, String password) {
        if (loginName == null || loginName.isBlank()) {
            throw new ApiException(ApiCodes.BAD_REQUEST, "loginName is required", 400);
        }
        String hash = null;
        if (password != null && !password.isBlank()) {
            hash = passwordHasher.hash(password);
        }
        UserRecord created = userStore.create(loginName.trim(), hash);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", created.getUserId());
        data.put("loginName", created.getLoginName());
        data.put("passwordSet", hash != null);
        return data;
    }

    public Map<String, Object> issueToken(long userId, Long ttlSeconds) {
        userStore.findById(userId).orElseThrow(
                () -> new ApiException(ApiCodes.BAD_REQUEST, "user not found", 400));
        String token = ttlSeconds == null
                ? accessTokenService.issue(userId)
                : accessTokenService.issue(userId, ttlSeconds);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", userId);
        data.put("token", token);
        return data;
    }

    public long validateToken(String token) {
        long userId = accessTokenService.validate(token);
        userStore.findById(userId).orElseThrow(
                () -> new ApiException(ApiCodes.UNAUTHORIZED, "user not found", 401));
        return userId;
    }

    public String storedPasswordHash(long userId) {
        return userStore.findPasswordHash(userId).orElse(null);
    }
}
