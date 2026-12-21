package com.gameapi.user;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.ApiMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/** 内部用户创建与 Token 签发、校验。完整注册不在本轮范围。 */
@RequiredArgsConstructor
public class UserAccountService {

    /** 用户存储。 */
    private final UserStore userStore;

    /** 密码哈希器。 */
    private final PasswordHasher passwordHasher;

    /** Token 服务。 */
    private final AccessTokenService accessTokenService;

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
                    ApiCodes.BAD_REQUEST, ApiMessages.LOGIN_NAME_REQUIRED.text(), HttpStatus.BAD_REQUEST);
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
                        ApiCodes.BAD_REQUEST, ApiMessages.USER_NOT_FOUND.text(), HttpStatus.BAD_REQUEST));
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
                        ApiCodes.UNAUTHORIZED, ApiMessages.USER_NOT_FOUND.text(), HttpStatus.UNAUTHORIZED));
        return userId;
    }

    /**
     * 读取已存储的密码哈希，仅供测试断言。
     *
     * @param userId 用户 ID
     * @return 密码哈希，未设置时为 null
     */
    public String storedPasswordHash(long userId) {
        return userStore.findPasswordHash(userId).orElse(null);
    }
}
