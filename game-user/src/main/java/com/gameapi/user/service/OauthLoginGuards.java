package com.gameapi.user.service;

import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.user.constant.LoginLimits;
import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.model.dto.LoginPolicyDTO;
import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.model.dto.OauthLoginCommandDTO;
import java.util.Locale;

/** 第三方登录入参与开关校验。 */
final class OauthLoginGuards {

    private OauthLoginGuards() {
        // 禁止实例化。
    }

    static LoginPolicyDTO requirePolicy(LoginPolicyDTO policy) {
        if (policy == null) {
            throw LoginFaults.methodDisabled();
        }
        return policy;
    }

    static OauthProvider requireProvider(String raw) {
        OauthProvider provider = OauthProvider.fromRaw(raw);
        if (provider == null) {
            throw OauthLoginFaults.oauthProviderInvalid();
        }
        return provider;
    }

    static void requireSwitch(OauthProvider provider, LoginPolicyDTO policy, String platform) {
        if (provider == OauthProvider.APPLE && !ios(platform)) {
            throw LoginFaults.methodDisabled();
        }
        if (!enabled(provider, policy)) {
            throw LoginFaults.methodDisabled();
        }
    }

    static void requireSecret(OauthLoginCommandDTO command) {
        boolean hasCode = LoginLimits.present(command.getAuthCode());
        boolean hasToken = LoginLimits.present(command.getToken());
        if (!hasCode && !hasToken) {
            throw OauthLoginFaults.oauthInvalid();
        }
        if (LoginLimits.tooLong(command.getAuthCode(), LoginLimits.OAUTH_SECRET_MAX_LENGTH)
                || LoginLimits.tooLong(command.getToken(), LoginLimits.OAUTH_SECRET_MAX_LENGTH)) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }

    static String requireProviderUserId(OauthIdentityDTO identity) {
        if (identity == null || !LoginLimits.present(identity.getProviderUserId())) {
            throw OauthLoginFaults.oauthInvalid();
        }
        String trimmed = identity.getProviderUserId().trim();
        if (trimmed.length() > LoginLimits.PROVIDER_USER_ID_MAX_LENGTH) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return trimmed;
    }

    static String blankToNull(String value) {
        if (!LoginLimits.present(value)) {
            return null;
        }
        return value.trim();
    }

    private static boolean enabled(OauthProvider provider, LoginPolicyDTO policy) {
        return switch (provider) {
            case GOOGLE -> policy.isGoogleLogin();
            case FACEBOOK -> policy.isFacebookLogin();
            case X -> policy.isXLogin();
            case TIKTOK -> policy.isTiktokLogin();
            case APPLE -> policy.isAppleLogin();
        };
    }

    private static boolean ios(String platform) {
        return platform != null
                && ClientHeaders.PLATFORM_IOS.equals(platform.trim().toLowerCase(Locale.ROOT));
    }
}
