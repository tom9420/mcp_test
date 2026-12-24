package com.gameapi.user.oauth;

import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.model.dto.OauthExchangeSpecDTO;

/** 各平台授权码换票参数。 */
final class OauthExchangeSpecs {

    private static final String GOOGLE_TOKEN = "https://oauth2.googleapis.com/token";

    private static final String FACEBOOK_TOKEN = "https://graph.facebook.com/v19.0/oauth/access_token";

    private static final String X_TOKEN = "https://api.twitter.com/2/oauth2/token";

    private static final String TIKTOK_TOKEN = "https://open.tiktokapis.com/v2/oauth/token/";

    private OauthExchangeSpecs() {
        // 禁止实例化。
    }

    static OauthExchangeSpecDTO google(String clientId) {
        return OauthTokenExchange.spec(
                GOOGLE_TOKEN,
                clientId,
                OauthEnvKeys.GOOGLE_CLIENT_SECRET,
                OauthEnvKeys.GOOGLE_REDIRECT_URI,
                OauthEnvKeys.ID_TOKEN_FIELD);
    }

    static OauthExchangeSpecDTO facebook(String appId) {
        return OauthTokenExchange.spec(
                FACEBOOK_TOKEN,
                appId,
                OauthEnvKeys.FACEBOOK_APP_SECRET,
                OauthEnvKeys.FACEBOOK_REDIRECT_URI,
                OauthEnvKeys.ACCESS_TOKEN_FIELD);
    }

    static OauthExchangeSpecDTO x() {
        String clientId = OauthHttpSupport.requireEnv(OauthEnvKeys.X_CLIENT_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.X_CLIENT_SECRET);
        return OauthTokenExchange.spec(
                X_TOKEN,
                clientId,
                OauthEnvKeys.X_CLIENT_SECRET,
                OauthEnvKeys.X_REDIRECT_URI,
                OauthEnvKeys.ACCESS_TOKEN_FIELD);
    }

    static OauthExchangeSpecDTO tiktok() {
        String clientKey = OauthHttpSupport.requireEnv(OauthEnvKeys.TIKTOK_CLIENT_KEY);
        OauthHttpSupport.requireEnv(OauthEnvKeys.TIKTOK_CLIENT_SECRET);
        return tiktokSpec(clientKey);
    }

    static OauthExchangeSpecDTO tiktokSpec(String clientKey) {
        return OauthExchangeSpecDTO.builder()
                .tokenUrl(TIKTOK_TOKEN)
                .clientId(clientKey)
                .secretKey(OauthEnvKeys.TIKTOK_CLIENT_SECRET)
                .redirectKey(OauthEnvKeys.TIKTOK_REDIRECT_URI)
                .tokenField(OauthEnvKeys.ACCESS_TOKEN_FIELD)
                .clientForm(OauthEnvKeys.CLIENT_KEY_FORM)
                .build();
    }
}
