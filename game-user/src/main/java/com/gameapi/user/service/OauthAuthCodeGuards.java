package com.gameapi.user.service;

import com.gameapi.user.constant.LoginLimits;
import com.gameapi.user.model.dto.OauthLoginCommandDTO;

/** 授权码登录的长度与 PKCE 入参校验。 */
final class OauthAuthCodeGuards {

    private OauthAuthCodeGuards() {
        // 禁止实例化。
    }

    static void requireProof(OauthLoginCommandDTO command, boolean hasCode) {
        if (tooLongSecret(command) || tooLongProof(command)) {
            throw OauthLoginFaults.oauthInvalid();
        }
        if (hasCode && missingProof(command)) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }

    private static boolean tooLongSecret(OauthLoginCommandDTO command) {
        return LoginLimits.tooLong(command.getAuthCode(), LoginLimits.OAUTH_SECRET_MAX_LENGTH)
                || LoginLimits.tooLong(command.getToken(), LoginLimits.OAUTH_SECRET_MAX_LENGTH);
    }

    private static boolean tooLongProof(OauthLoginCommandDTO command) {
        return LoginLimits.tooLong(command.getState(), LoginLimits.OAUTH_STATE_MAX_LENGTH)
                || LoginLimits.tooLong(command.getCodeVerifier(), LoginLimits.OAUTH_VERIFIER_MAX_LENGTH);
    }

    private static boolean missingProof(OauthLoginCommandDTO command) {
        return !LoginLimits.present(command.getState()) || !LoginLimits.present(command.getCodeVerifier());
    }
}
