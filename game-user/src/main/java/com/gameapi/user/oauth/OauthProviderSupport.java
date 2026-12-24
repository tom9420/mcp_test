package com.gameapi.user.oauth;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.model.dto.OauthVerifyCommandDTO;
import com.gameapi.user.service.OauthLoginFaults;

/** 第三方身份组装、Google 声明与 Apple 换票辅助。 */
final class OauthProviderSupport {

    private static final String GOOGLE_TOKENINFO = "https://oauth2.googleapis.com/tokeninfo?id_token=";

    private static final String GOOGLE_ACCESSINFO = "https://oauth2.googleapis.com/tokeninfo?access_token=";

    private static final String APPLE_TOKEN = "https://appleid.apple.com/auth/token";

    private static final String GOOGLE_ISS = "https://accounts.google.com";

    private static final String GOOGLE_ISS_HOST = "accounts.google.com";

    private static final int JWT_DOTS = 2;

    private OauthProviderSupport() {
        // 禁止实例化。
    }

    static OauthIdentityDTO identity(String providerUserId, String email) {
        if (providerUserId == null || providerUserId.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return OauthIdentityDTO.builder()
                .providerUserId(providerUserId.trim())
                .email(email)
                .build();
    }

    static String verifiedEmail(String json) {
        if (!OauthJsonSupport.flag(json, "email_verified")) {
            return null;
        }
        return OauthJsonSupport.text(json, "email");
    }

    static void requireGoogleClaims(String body, String clientId) {
        String audience = OauthJsonSupport.text(body, "aud");
        String issuer = OauthJsonSupport.text(body, "iss");
        if (audience == null || !audience.equals(clientId) || !googleIssuer(issuer)) {
            throw OauthLoginFaults.oauthInvalid();
        }
        Long exp = OauthJsonSupport.number(body, "exp");
        if (exp == null || exp < UtcTimes.now().getEpochSecond()) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }

    static String googleInfoUrl(String token) {
        if (token.chars().filter(ch -> ch == '.').count() == JWT_DOTS) {
            return GOOGLE_TOKENINFO;
        }
        return GOOGLE_ACCESSINFO;
    }

    static void requireAppleEnv() {
        OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_CLIENT_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_TEAM_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_KEY_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_PRIVATE_KEY);
    }

    static String exchangeApple(OauthHttpSupport httpSupport, OauthVerifyCommandDTO command) {
        String authCode = command.getAuthCode();
        if (authCode == null || authCode.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        String clientId = OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_CLIENT_ID);
        String redirect = OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_REDIRECT_URI);
        String form = OauthEnvKeys.AUTH_CODE_FORM_PREFIX
                + OauthHttpSupport.encode(authCode)
                + OauthEnvKeys.CLIENT_ID_FORM
                + OauthHttpSupport.encode(clientId)
                + OauthEnvKeys.CLIENT_SECRET_FORM
                + OauthHttpSupport.encode(AppleClientSecrets.issue())
                + OauthEnvKeys.REDIRECT_URI_FORM
                + OauthHttpSupport.encode(redirect)
                + OauthTokenExchange.verifierForm(command.getCodeVerifier());
        return OauthTokenExchange.requireToken(httpSupport.postForm(APPLE_TOKEN, form), OauthEnvKeys.ID_TOKEN_FIELD);
    }

    private static boolean googleIssuer(String issuer) {
        return GOOGLE_ISS.equals(issuer) || GOOGLE_ISS_HOST.equals(issuer);
    }
}
