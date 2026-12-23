package com.gameapi.user.service;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** 验证码与校验令牌的 HMAC 哈希。 */
public final class VerifyCodeHasher {

    private static final String HMAC_ALG = "HmacSHA256";

    private final byte[] secret;

    /**
     * 使用 HMAC 密钥构造。
     *
     * @param secret HMAC 密钥
     */
    public VerifyCodeHasher(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("game.auth.code-hmac-secret is required");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 计算验证码哈希。
     *
     * @param codeRequestId 请求号
     * @param code 验证码
     * @return 十六进制哈希
     */
    public String hashCode(String codeRequestId, String code) {
        return hmac(codeRequestId + ":" + code);
    }

    /**
     * 计算校验令牌哈希。
     *
     * @param verifyToken 校验令牌
     * @return 十六进制哈希
     */
    public String hashToken(String verifyToken) {
        return hmac("vt:" + verifyToken);
    }

    /**
     * 常量时间比较两个哈希。
     *
     * @param expected 期望哈希
     * @param actual 实际哈希
     * @return 相等时返回 true
     */
    public boolean matches(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        byte[] left = expected.getBytes(StandardCharsets.UTF_8);
        byte[] right = actual.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(left, right);
    }

    private String hmac(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(secret, HMAC_ALG));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("code hmac unavailable", ex);
        }
    }
}
