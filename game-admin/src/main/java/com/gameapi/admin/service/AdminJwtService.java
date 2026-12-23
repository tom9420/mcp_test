package com.gameapi.admin.service;

import com.gameapi.admin.model.dto.AdminJwtClaims;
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

/** 后台 HS256 JWT。载荷只含身份与 Token 版本。 */
public final class AdminJwtService {

    private static final String HMAC_ALG = "HmacSHA256";

    private static final int TOKEN_PARTS = 3;

    private static final int SIGNATURE_INDEX = TOKEN_PARTS - 1;

    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();

    private final byte[] secret;

    private final long defaultTtlSeconds;

    /**
     * 构造 JWT 服务。
     *
     * @param secret HMAC 密钥
     * @param defaultTtlSeconds 默认有效秒数
     */
    public AdminJwtService(String secret, long defaultTtlSeconds) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("admin jwt secret is required");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.defaultTtlSeconds = defaultTtlSeconds;
    }

    /**
     * 签发后台 JWT。
     *
     * @param operatorId 操作员 ID
     * @param tokenVersion Token 版本
     * @return JWT
     */
    public String issue(long operatorId, int tokenVersion) {
        Instant expiry = UtcTimes.now().plusSeconds(defaultTtlSeconds);
        String payload =
                "{\"sub\":\"" + operatorId + "\",\"tv\":" + tokenVersion + ",\"exp\":" + expiry.getEpochSecond() + "}";
        String headerPart = B64.encodeToString(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String payloadPart = B64.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String signingInput = headerPart + "." + payloadPart;
        return signingInput + "." + B64.encodeToString(hmac(signingInput));
    }

    /**
     * 校验 JWT 并返回身份声明。
     *
     * @param token JWT
     * @return 声明
     */
    public AdminJwtClaims validate(String token) {
        if (token == null || token.isBlank()) {
            throw unauthorized(ApiMessages.MISSING_TOKEN.text());
        }
        String[] parts = token.split("\\.");
        if (parts.length != TOKEN_PARTS) {
            throw unauthorized(ApiMessages.INVALID_TOKEN.text());
        }
        byte[] expected = hmac(parts[0] + "." + parts[1]);
        byte[] actual = AdminJwtParser.decodePart(parts[SIGNATURE_INDEX]);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw unauthorized(ApiMessages.INVALID_TOKEN.text());
        }
        return AdminJwtParser.parsePayload(parts[1]);
    }

    private byte[] hmac(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(secret, HMAC_ALG));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("admin jwt hmac failed", ex);
        }
    }

    private static ApiException unauthorized(String message) {
        return new ApiException(ApiCodes.UNAUTHORIZED, message, HttpURLConnection.HTTP_UNAUTHORIZED);
    }
}
