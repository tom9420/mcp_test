package com.gameapi.user;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import com.gameapi.common.HttpStatuses;
import com.gameapi.common.UtcTimes;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * HMAC access tokens. Payload is userId.expiryEpochMilli.
 */
public final class AccessTokenService {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final String INVALID_TOKEN = "invalid token";
    private static final int TOKEN_PARTS = 2;

    private final byte[] secret;
    private final long defaultTtlSeconds;

    public AccessTokenService(String secret, long defaultTtlSeconds) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("token secret is required");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.defaultTtlSeconds = defaultTtlSeconds;
    }

    public String issue(long userId) {
        return issue(userId, defaultTtlSeconds);
    }

    public String issue(long userId, long ttlSeconds) {
        Instant expiresAt = UtcTimes.now().plusSeconds(ttlSeconds);
        return issueUntil(userId, expiresAt);
    }

    public String issueUntil(long userId, Instant expiresAt) {
        String payload = userId + "." + expiresAt.toEpochMilli();
        String body = base64(payload.getBytes(StandardCharsets.UTF_8));
        String signature = base64(hmac(body));
        return body + "." + signature;
    }

    public long validate(String token) {
        if (token == null || token.isBlank()) {
            throw new ApiException(ApiCodes.UNAUTHORIZED, "missing token", HttpStatuses.UNAUTHORIZED);
        }
        String[] parts = token.split("\\.");
        if (parts.length != TOKEN_PARTS) {
            throw new ApiException(ApiCodes.UNAUTHORIZED, INVALID_TOKEN, HttpStatuses.UNAUTHORIZED);
        }
        byte[] expected = hmac(parts[0]);
        byte[] actual;
        try {
            actual = Base64.getUrlDecoder().decode(parts[1]);
        } catch (IllegalArgumentException ex) {
            ApiException invalid = new ApiException(
                    ApiCodes.UNAUTHORIZED, INVALID_TOKEN, HttpStatuses.UNAUTHORIZED);
            invalid.initCause(ex);
            throw invalid;
        }
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new ApiException(ApiCodes.UNAUTHORIZED, INVALID_TOKEN, HttpStatuses.UNAUTHORIZED);
        }
        String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        String[] fields = payload.split("\\.");
        if (fields.length != TOKEN_PARTS) {
            throw new ApiException(ApiCodes.UNAUTHORIZED, INVALID_TOKEN, HttpStatuses.UNAUTHORIZED);
        }
        long userId = Long.parseLong(fields[0]);
        long expiresAt = Long.parseLong(fields[1]);
        if (UtcTimes.now().toEpochMilli() >= expiresAt) {
            throw new ApiException(ApiCodes.TOKEN_EXPIRED, "token expired", HttpStatuses.UNAUTHORIZED);
        }
        return userId;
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
