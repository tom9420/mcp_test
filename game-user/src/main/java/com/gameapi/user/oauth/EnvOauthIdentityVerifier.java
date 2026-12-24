package com.gameapi.user.oauth;

import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.model.dto.OauthVerifyCommandDTO;
import com.gameapi.user.service.OauthIdentityVerifier;
import com.gameapi.user.service.OauthLoginFaults;

/** 生产第三方校验。未配置凭据时失败关闭。 */
public final class EnvOauthIdentityVerifier implements OauthIdentityVerifier {

    private static final String FACEBOOK_ME = "https://graph.facebook.com/me?fields=id,email&access_token=";

    private static final String X_ME = "https://api.twitter.com/2/users/me";

    private static final String TIKTOK_USER = "https://open.tiktokapis.com/v2/user/info/?fields=open_id";

    private final OauthHttpSupport httpSupport;
    private final AppleJwtVerifier appleJwtVerifier;

    /**
     * 构造生产校验器。
     *
     * @param httpSupport 出站 HTTP
     */
    public EnvOauthIdentityVerifier(OauthHttpSupport httpSupport) {
        this.httpSupport = httpSupport;
        this.appleJwtVerifier = new AppleJwtVerifier(httpSupport);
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
        if (command == null || command.currentProvider() == null) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return command.currentProvider();
    }

    private OauthIdentityDTO google(OauthVerifyCommandDTO command) {
        String clientId = OauthHttpSupport.requireEnv(OauthEnvKeys.GOOGLE_CLIENT_ID);
        OauthHttpSupport.requireEnv(OauthEnvKeys.GOOGLE_CLIENT_SECRET);
        String token = OauthTokenExchange.tokenOrExchange(httpSupport, command, OauthExchangeSpecs.google(clientId));
        String body = httpSupport.get(OauthProviderSupport.googleInfoUrl(token) + OauthHttpSupport.encode(token));
        OauthProviderSupport.requireGoogleClaims(body, clientId);
        return OauthProviderSupport.identity(
                OauthJsonSupport.text(body, "sub"), OauthProviderSupport.verifiedEmail(body));
    }

    private OauthIdentityDTO facebook(OauthVerifyCommandDTO command) {
        String appId = OauthHttpSupport.requireEnv(OauthEnvKeys.FACEBOOK_APP_ID);
        String appSecret = OauthHttpSupport.requireEnv(OauthEnvKeys.FACEBOOK_APP_SECRET);
        String access = OauthTokenExchange.tokenOrExchange(httpSupport, command, OauthExchangeSpecs.facebook(appId));
        FacebookTokenInspector.requireOwned(httpSupport, access, appId, appSecret);
        String profile = httpSupport.get(FACEBOOK_ME + OauthHttpSupport.encode(access));
        return OauthProviderSupport.identity(
                OauthJsonSupport.text(profile, "id"), OauthProviderSupport.verifiedEmail(profile));
    }

    private OauthIdentityDTO x(OauthVerifyCommandDTO command) {
        String access = OauthTokenExchange.exchangeOnly(httpSupport, command, OauthExchangeSpecs.x());
        String body = httpSupport.getBearer(X_ME, access);
        return OauthProviderSupport.identity(OauthJsonSupport.text(body, "id"), null);
    }

    private OauthIdentityDTO tiktok(OauthVerifyCommandDTO command) {
        String access = OauthTokenExchange.exchangeOnly(httpSupport, command, OauthExchangeSpecs.tiktok());
        String body = httpSupport.getBearer(TIKTOK_USER, access);
        return OauthProviderSupport.identity(OauthJsonSupport.text(body, "open_id"), null);
    }

    private OauthIdentityDTO apple(OauthVerifyCommandDTO command) {
        OauthProviderSupport.requireAppleEnv();
        String idToken = command.getToken();
        if (idToken == null || idToken.isBlank()) {
            idToken = OauthProviderSupport.exchangeApple(httpSupport, command);
        }
        return appleJwtVerifier.verify(idToken, OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_CLIENT_ID));
    }
}
