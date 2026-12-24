package com.gameapi.user.oauth;

import com.gameapi.user.service.OauthLoginFaults;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Apple identity token 的分段与 Base64 解码。 */
final class AppleJwtCodec {

    static final int JWT_PARTS = 3;

    static final int SIG_INDEX = 2;

    private AppleJwtCodec() {
        // 禁止实例化。
    }

    static String[] split(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        String[] parts = idToken.split("\\.");
        if (parts.length != JWT_PARTS) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return parts;
    }

    static String decode(String part) {
        try {
            return new String(Base64.getUrlDecoder().decode(part), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            RuntimeException invalid = OauthLoginFaults.oauthInvalid();
            invalid.initCause(ex);
            throw invalid;
        }
    }
}
