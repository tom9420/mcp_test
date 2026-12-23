package com.gameapi.user.oauth;

import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.service.OauthLoginFaults;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** 解析 Apple identity token 的稳定主体。凭据未配置时不会走到这里。 */
public final class AppleIdentityTokens {

    private static final int JWT_PARTS = 3;

    private static final String APPLE_ISS = "https://appleid.apple.com";

    private AppleIdentityTokens() {
        // 禁止实例化。
    }

    /**
     * 从 identity token 取出平台用户 ID。
     *
     * @param idToken Apple identity token
     * @param clientId 已配置的客户端 ID
     * @return 平台身份
     */
    public static OauthIdentityDTO parse(String idToken, String clientId) {
        requirePresent(idToken, clientId);
        String payload = decode(splitPayload(idToken));
        String subject = requireClaims(payload, clientId);
        return OauthIdentityDTO.builder()
                .providerUserId(subject)
                .email(OauthHttpSupport.jsonString(payload, "email"))
                .build();
    }

    private static void requirePresent(String idToken, String clientId) {
        if (idToken == null || idToken.isBlank() || clientId == null || clientId.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }

    private static String splitPayload(String idToken) {
        String[] parts = idToken.split("\\.");
        if (parts.length != JWT_PARTS) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return parts[1];
    }

    private static String requireClaims(String payload, String clientId) {
        String issuer = OauthHttpSupport.jsonString(payload, "iss");
        String audience = OauthHttpSupport.jsonString(payload, "aud");
        String subject = OauthHttpSupport.jsonString(payload, "sub");
        if (!APPLE_ISS.equals(issuer) || !clientId.equals(audience) || subject == null || subject.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return subject.trim();
    }

    private static String decode(String part) {
        try {
            return new String(Base64.getUrlDecoder().decode(part), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            RuntimeException invalid = OauthLoginFaults.oauthInvalid();
            invalid.initCause(ex);
            throw invalid;
        }
    }
}
