package com.gameapi.user.service;

import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.common.exception.ApiException;
import com.gameapi.common.util.UtcTimes;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** HMAC 访问 Token。载荷为 userId.expiryEpochMilli。 */
public final class AccessTokenService {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final int TOKEN_PARTS = 2;

    private final byte[] secret;
    private final long defaultTtlSeconds;

    /**
     * 构造 Token 服务。
     *
     * @param secret HMAC 密钥
     * @param defaultTtlSeconds 默认有效秒数
     */
    public AccessTokenService(String secret, long defaultTtlSeconds) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("token secret is required");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.defaultTtlSeconds = defaultTtlSeconds;
    }

    /**
     * 使用默认有效期签发 Token。
     *
     * @param userId 用户 ID
     * @return Token
     */
    public String issue(long userId) {
        return issue(userId, defaultTtlSeconds);
    }

    /**
     * 按指定有效期签发 Token。
     *
     * @param userId 用户 ID
     * @param ttlSeconds 有效秒数
     * @return Token
     */
    public String issue(long userId, long ttlSeconds) {
        Instant expiresAt = UtcTimes.now().plusSeconds(ttlSeconds);
        return issueUntil(userId, expiresAt);
    }

    /**
     * 签发截止到指定时刻的 Token。
     *
     * @param userId 用户 ID
     * @param expiresAt 过期时刻
     * @return Token
     */
    public String issueUntil(long userId, Instant expiresAt) {
        String payload = userId + "." + expiresAt.toEpochMilli();
        String body = base64(payload.getBytes(StandardCharsets.UTF_8));
        String signature = base64(hmac(body));
        return body + "." + signature;
    }

    /**
     * 校验 Token 并返回用户 ID。
     *
     * @param token 访问 Token
     * @return 用户 ID
     */
    public long validate(String token) {
        requirePresent(token);
        String[] parts = splitToken(token);
        byte[] expected = hmac(parts[0]);
        byte[] actual = decodeSignature(parts[1]);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw unauthorized(ApiMessages.INVALID_TOKEN.text());
        }
        return parsePayload(parts[0]);
    }

    private static void requirePresent(String token) {
        if (token == null || token.isBlank()) {
            throw unauthorized(ApiMessages.MISSING_TOKEN.text());
        }
    }

    private static String[] splitToken(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != TOKEN_PARTS) {
            throw unauthorized(ApiMessages.INVALID_TOKEN.text());
        }
        return parts;
    }

    private static byte[] decodeSignature(String signature) {
        try {
            return Base64.getUrlDecoder().decode(signature);
        } catch (IllegalArgumentException ex) {
            ApiException invalid = unauthorized(ApiMessages.INVALID_TOKEN.text());
            invalid.initCause(ex);
            throw invalid;
        }
    }

    private long parsePayload(String body) {
        String payload;
        try {
            payload = new String(Base64.getUrlDecoder().decode(body), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            ApiException invalid = unauthorized(ApiMessages.INVALID_TOKEN.text());
            invalid.initCause(ex);
            throw invalid;
        }
        String[] fields = payload.split("\\.");
        if (fields.length != TOKEN_PARTS) {
            throw unauthorized(ApiMessages.INVALID_TOKEN.text());
        }
        long userId;
        long expiresAt;
        try {
            userId = Long.parseLong(fields[0]);
            expiresAt = Long.parseLong(fields[1]);
        } catch (NumberFormatException ex) {
            ApiException invalid = unauthorized(ApiMessages.INVALID_TOKEN.text());
            invalid.initCause(ex);
            throw invalid;
        }
        if (UtcTimes.now().toEpochMilli() >= expiresAt) {
            throw new ApiException(
                    ApiCodes.TOKEN_EXPIRED, ApiMessages.TOKEN_EXPIRED.text(), HttpURLConnection.HTTP_UNAUTHORIZED);
        }
        return userId;
    }

    private static ApiException unauthorized(String message) {
        return new ApiException(ApiCodes.UNAUTHORIZED, message, HttpURLConnection.HTTP_UNAUTHORIZED);
    }

    private byte[] hmac(String body) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(secret, HMAC_ALG));
            return mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("hmac unavailable", ex);
        }
    }

    private static String base64(byte[] raw) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }
}
