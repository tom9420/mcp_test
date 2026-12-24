package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.user.model.dto.IssuedTokenDTO;
import com.gameapi.user.model.dto.UserCreatedDTO;
import com.gameapi.user.model.dto.UserRecord;
import java.net.HttpURLConnection;
import lombok.RequiredArgsConstructor;

/** 内部用户创建与 Token 签发、校验。公开注册见 RegisterService。 */
@RequiredArgsConstructor
public class UserAccountService {

    private final UserStore userStore;
    private final PasswordHasher passwordHasher;
    private final AccessTokenService accessTokenService;
    private final UserLoginRestrictionGuard loginRestrictionGuard;

    /**
     * 内部创建用户。
     *
     * @param loginName 登录名
     * @param password 明文密码，可空
     * @return 创建结果
     */
    public UserCreatedDTO createInternal(String loginName, String password) {
        if (loginName == null || loginName.isBlank()) {
            throw new ApiException(
                    ApiCodes.BAD_REQUEST, ApiMessages.LOGIN_NAME_REQUIRED.text(), HttpURLConnection.HTTP_BAD_REQUEST);
        }
        String hash = null;
        if (password != null && !password.isBlank()) {
            hash = passwordHasher.hash(password);
        }
        UserRecord created = userStore.create(loginName.trim(), hash);
        return UserCreatedDTO.builder()
                .userId(created.getUserId())
                .loginName(created.getLoginName())
                .passwordSet(hash != null)
                .build();
    }

    /**
     * 为已存在用户签发 Token。
     *
     * @param userId 用户 ID
     * @param ttlSeconds 有效秒数，空则使用默认值
     * @return 签发结果
     */
    public IssuedTokenDTO issueToken(long userId, Long ttlSeconds) {
        userStore
                .findById(userId)
                .orElseThrow(() -> new ApiException(
                        ApiCodes.NOT_FOUND, ApiMessages.USER_NOT_FOUND.text(), HttpURLConnection.HTTP_NOT_FOUND));
        loginRestrictionGuard.requireLoginAllowed(userId);
        String token =
                ttlSeconds == null ? accessTokenService.issue(userId) : accessTokenService.issue(userId, ttlSeconds);
        return IssuedTokenDTO.builder().userId(userId).token(token).build();
    }

    /**
     * 校验 Token 并确认用户仍存在。
     *
     * @param token 访问 Token
     * @return 用户 ID
     */
    public long validateToken(String token) {
        long userId = accessTokenService.validate(token);
        userStore
                .findById(userId)
                .orElseThrow(() -> new ApiException(
                        ApiCodes.UNAUTHORIZED, ApiMessages.USER_NOT_FOUND.text(), HttpURLConnection.HTTP_UNAUTHORIZED));
        loginRestrictionGuard.requireLoginAllowed(userId);
        return userId;
    }
}
