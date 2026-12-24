package com.gameapi.user.oauth;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.service.OauthLoginFaults;

/** Apple identity token 的算法与标准声明校验。 */
final class AppleJwtClaims {

    private static final int CLOCK_SKEW_SECONDS = 60;

    private static final String APPLE_ISS = "https://appleid.apple.com";

    private static final String ALG_RS256 = "RS256";

    private AppleJwtClaims() {
        // 禁止实例化。
    }

    static void requireAlg(String header) {
        String alg = OauthJsonSupport.text(header, "alg");
        if (!ALG_RS256.equals(alg)) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }

    static String requireSubject(String payload, String clientId) {
        requireIssuerAudience(payload, clientId);
        requireTime(payload);
        return OauthJsonSupport.text(payload, "sub").trim();
    }

    private static void requireIssuerAudience(String payload, String clientId) {
        String issuer = OauthJsonSupport.text(payload, "iss");
        String audience = OauthJsonSupport.text(payload, "aud");
        String subject = OauthJsonSupport.text(payload, "sub");
        if (!APPLE_ISS.equals(issuer) || !clientId.equals(audience) || subject == null || subject.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }

    private static void requireTime(String payload) {
        Long exp = OauthJsonSupport.number(payload, "exp");
        Long nbf = OauthJsonSupport.number(payload, "nbf");
        long now = UtcTimes.now().getEpochSecond();
        if (exp == null || exp + CLOCK_SKEW_SECONDS < now) {
            throw OauthLoginFaults.oauthInvalid();
        }
        if (nbf != null && nbf - CLOCK_SKEW_SECONDS > now) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }
}
