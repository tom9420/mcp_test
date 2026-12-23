package com.gameapi.user.oauth;

import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.model.dto.OauthExchangeSpecDTO;
import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.model.dto.OauthVerifyCommandDTO;
import com.gameapi.user.service.OauthIdentityVerifier;
import com.gameapi.user.service.OauthLoginFaults;

/** 生产第三方校验。未配置凭据时失败关闭。 */
public final class EnvOauthIdentityVerifier implements OauthIdentityVerifier {

    private static final String GOOGLE_TOKENINFO = "https://oauth2.googleapis.com/tokeninfo?id_token=";

    private static final String GOOGLE_TOKEN = "https://oauth2.googleapis.com/token";

    private static final String FACEBOOK_ME = "https://graph.facebook.com/me?fields=id,email&access_token=";

    private static final String FACEBOOK_TOKEN = "https://graph.facebook.com/v19.0/oauth/access_token";

    private static final String X_ME = "https://api.twitter.com/2/users/me";

    private static final String X_TOKEN = "https://api.twitter.com/2/oauth2/token";

    private static final String TIKTOK_USER = "https://open.tiktokapis.com/v2/user/info/?fields=open_id";

    private static final String TIKTOK_TOKEN = "https://open.tiktokapis.com/v2/oauth/token/";

    private final OauthHttpSupport httpSupport;

    /**
     * 构造生产校验器。
     *
     * @param httpSupport 出站 HTTP
     */
    public EnvOauthIdentityVerifier(OauthHttpSupport httpSupport) {
        this.httpSupport = httpSupport;
    }

    /**
     * 校验第三方凭据。
     *
     * @param command 校验命令
     * @return 平台身份
     */
    @Override
    public OauthIdentityDTO verify(OauthVerifyCommandDTO command) {
        OauthProvider provider = requireProvider(command);
        return switch (provider) {
            case GOOGLE -> google(command);
            case FACEBOOK -> facebook(command);
            case X -> x(command);
            case TIKTOK -> tiktok(command);
            case APPLE -> apple(command);
        };
    }

    private static OauthProvider requireProvider(OauthVerifyCommandDTO command) {
        if (command == null) {
            throw OauthLoginFaults.oauthInvalid();
        }
        OauthProvider provider = command.currentProvider();
        if (provider == null) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return provider;
    }

    private OauthIdentityDTO google(OauthVerifyCommandDTO command) {
        String clientId = OauthHttpSupport.requireEnv(OauthEnvKeys.GOOGLE_CLIENT_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.GOOGLE_CLIENT_SECRET);
        String idToken = tokenOrExchange(
                command,
                OauthExchangeSpecDTO.builder()
                        .tokenUrl(GOOGLE_TOKEN)
                        .clientId(clientId)
                        .secretKey(OauthEnvKeys.GOOGLE_CLIENT_SECRET)
                        .redirectKey(OauthEnvKeys.GOOGLE_REDIRECT_URI)
                        .tokenField(OauthEnvKeys.ID_TOKEN_FIELD)
                        .build());
        String body = httpSupport.get(GOOGLE_TOKENINFO + OauthHttpSupport.encode(idToken));
        String audience = OauthHttpSupport.jsonString(body, "aud");
        if (audience == null || !audience.equals(clientId)) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return identity(OauthHttpSupport.jsonString(body, "sub"), OauthHttpSupport.jsonString(body, "email"));
    }

    private OauthIdentityDTO facebook(OauthVerifyCommandDTO command) {
        String appId = OauthHttpSupport.requireEnv(OauthEnvKeys.FACEBOOK_APP_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.FACEBOOK_APP_SECRET);
        String access = tokenOrExchange(
                command,
                OauthExchangeSpecDTO.builder()
                        .tokenUrl(FACEBOOK_TOKEN)
                        .clientId(appId)
                        .secretKey(OauthEnvKeys.FACEBOOK_APP_SECRET)
                        .redirectKey(OauthEnvKeys.FACEBOOK_REDIRECT_URI)
                        .tokenField(OauthEnvKeys.ACCESS_TOKEN_FIELD)
                        .build());
        String body = httpSupport.get(FACEBOOK_ME + OauthHttpSupport.encode(access));
        return identity(OauthHttpSupport.jsonString(body, "id"), OauthHttpSupport.jsonString(body, "email"));
    }

    private OauthIdentityDTO x(OauthVerifyCommandDTO command) {
        String clientId = OauthHttpSupport.requireEnv(OauthEnvKeys.X_CLIENT_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.X_CLIENT_SECRET);
        String access = tokenOrExchange(
                command,
                OauthExchangeSpecDTO.builder()
                        .tokenUrl(X_TOKEN)
                        .clientId(clientId)
                        .secretKey(OauthEnvKeys.X_CLIENT_SECRET)
                        .redirectKey(OauthEnvKeys.X_REDIRECT_URI)
                        .tokenField(OauthEnvKeys.ACCESS_TOKEN_FIELD)
                        .build());
        String body = httpSupport.getBearer(X_ME, access);
        return identity(OauthHttpSupport.jsonString(body, "id"), null);
    }

    private OauthIdentityDTO tiktok(OauthVerifyCommandDTO command) {
        String clientKey = OauthHttpSupport.requireEnv(OauthEnvKeys.TIKTOK_CLIENT_KEY);
        OauthHttpSupport.requireEnv(OauthEnvKeys.TIKTOK_CLIENT_SECRET);
        String access = tokenOrExchange(
                command,
                OauthExchangeSpecDTO.builder()
                        .tokenUrl(TIKTOK_TOKEN)
                        .clientId(clientKey)
                        .secretKey(OauthEnvKeys.TIKTOK_CLIENT_SECRET)
                        .redirectKey(OauthEnvKeys.TIKTOK_REDIRECT_URI)
                        .tokenField(OauthEnvKeys.ACCESS_TOKEN_FIELD)
                        .build());
        String body = httpSupport.getBearer(TIKTOK_USER, access);
        String openId = OauthHttpSupport.jsonString(body, "open_id");
        return identity(openId, null);
    }

    private OauthIdentityDTO apple(OauthVerifyCommandDTO command) {
        OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_CLIENT_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_TEAM_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_KEY_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_PRIVATE_KEY);
        String idToken = command.getToken();
        if (idToken == null || idToken.isBlank()) {
            String redirect = OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_REDIRECT_URI);
            idToken = exchangeApple(command.getAuthCode(), redirect);
        }
        return AppleIdentityTokens.parse(idToken, OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_CLIENT_ID));
    }

    private String tokenOrExchange(OauthVerifyCommandDTO command, OauthExchangeSpecDTO spec) {
        if (command.getToken() != null && !command.getToken().isBlank()) {
            return command.getToken().trim();
        }
        String redirect = OauthHttpSupport.requireEnv(spec.getRedirectKey());
        String secret = OauthHttpSupport.requireEnv(spec.getSecretKey());
        String form = OauthEnvKeys.AUTH_CODE_FORM_PREFIX
                + OauthHttpSupport.encode(command.getAuthCode())
                + "&client_id="
                + OauthHttpSupport.encode(spec.getClientId())
                + "&client_secret="
                + OauthHttpSupport.encode(secret)
                + OauthEnvKeys.REDIRECT_URI_FORM
                + OauthHttpSupport.encode(redirect);
        String body = httpSupport.postForm(spec.getTokenUrl(), form);
        String token = OauthHttpSupport.jsonString(body, spec.getTokenField());
        if (token == null || token.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return token;
    }

    private String exchangeApple(String authCode, String redirect) {
        if (authCode == null || authCode.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        String clientId = OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_CLIENT_ID);
        String form = OauthEnvKeys.AUTH_CODE_FORM_PREFIX
                + OauthHttpSupport.encode(authCode)
                + "&client_id="
                + OauthHttpSupport.encode(clientId)
                + OauthEnvKeys.REDIRECT_URI_FORM
                + OauthHttpSupport.encode(redirect);
        String body = httpSupport.postForm("https://appleid.apple.com/auth/token", form);
        String idToken = OauthHttpSupport.jsonString(body, OauthEnvKeys.ID_TOKEN_FIELD);
        if (idToken == null || idToken.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return idToken;
    }

    private static OauthIdentityDTO identity(String providerUserId, String email) {
        if (providerUserId == null || providerUserId.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return OauthIdentityDTO.builder()
                .providerUserId(providerUserId.trim())
                .email(email)
                .build();
    }
}
