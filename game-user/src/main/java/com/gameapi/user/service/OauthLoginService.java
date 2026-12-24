package com.gameapi.user.service;

import com.gameapi.user.enums.OauthProvider;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.LoginPolicyDTO;
import com.gameapi.user.model.dto.LoginResultDTO;
import com.gameapi.user.model.dto.OauthAccountCommandDTO;
import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.model.dto.OauthLoginCommandDTO;
import com.gameapi.user.model.dto.OauthVerifyCommandDTO;
import java.util.Optional;

/** 第三方登录。只按 provider 与平台用户 ID 匹配，不按邮箱合并。 */
public final class OauthLoginService {

    private final LoginStore loginStore;
    private final OauthIdentityVerifier identityVerifier;
    private final LoginSessionService sessionService;
    private final OauthAuthCodeStore authCodeStore;
    private final VerifyCodeHasher hasher;

    /**
     * 构造第三方登录服务。
     *
     * @param loginStore 登录存储
     * @param identityVerifier 第三方校验端口
     * @param sessionService 登录会话
     * @param authCodeStore 授权码一次性消费存储
     * @param hasher 授权码哈希器
     */
    public OauthLoginService(
            LoginStore loginStore,
            OauthIdentityVerifier identityVerifier,
            LoginSessionService sessionService,
            OauthAuthCodeStore authCodeStore,
            VerifyCodeHasher hasher) {
        this.loginStore = loginStore;
        this.identityVerifier = identityVerifier;
        this.sessionService = sessionService;
        this.authCodeStore = authCodeStore;
        this.hasher = hasher;
    }

    /**
     * 第三方登录。没有绑定则创建新账号。
     *
     * @param command 登录命令
     * @return 登录结果
     */
    public LoginResultDTO login(OauthLoginCommandDTO command) {
        LoginPolicyDTO policy = OauthLoginGuards.requirePolicy(command.getPolicy());
        OauthProvider provider = OauthLoginGuards.requireProvider(command.getProvider());
        OauthLoginGuards.requireSwitch(provider, policy, command.getPlatform());
        OauthLoginGuards.requireSecret(command);
        consumeAuthCode(command);
        OauthIdentityDTO identity = identityVerifier.verify(OauthVerifyCommandDTO.builder()
                .provider(provider)
                .authCode(OauthLoginGuards.blankToNull(command.getAuthCode()))
                .token(OauthLoginGuards.blankToNull(command.getToken()))
                .state(OauthLoginGuards.blankToNull(command.getState()))
                .codeVerifier(OauthLoginGuards.blankToNull(command.getCodeVerifier()))
                .platform(command.getPlatform())
                .build());
        String providerUserId = OauthLoginGuards.requireProviderUserId(identity);
        long userId = resolveUserId(provider, providerUserId);
        LoginAccountDTO account = sessionService.requireAccount(userId);
        return sessionService.complete(account, command.getDeviceId(), command.getPlatform());
    }

    private void consumeAuthCode(OauthLoginCommandDTO command) {
        String authCode = OauthLoginGuards.blankToNull(command.getAuthCode());
        if (authCode == null) {
            return;
        }
        pingStore();
        String codeHash = hasher.hashToken("oauth-code:" + authCode);
        String stateHash = hasher.hashToken("oauth-state:" + command.getState().trim());
        boolean consumed = authCodeStore.consumeOnce(codeHash, stateHash);
        if (!consumed) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }

    private void pingStore() {
        try {
            authCodeStore.ping();
        } catch (IllegalStateException ex) {
            throw LoginFaults.storeUnavailable(ex);
        }
    }

    private long resolveUserId(OauthProvider provider, String providerUserId) {
        Optional<Long> bound = loginStore.findUserIdByOauth(provider, providerUserId);
        if (bound.isPresent()) {
            return bound.get();
        }
        return loginStore.createOauthAccount(OauthAccountCommandDTO.builder()
                .provider(provider)
                .providerUserId(providerUserId)
                .build());
    }
}
