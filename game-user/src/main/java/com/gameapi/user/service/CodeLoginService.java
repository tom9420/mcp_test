package com.gameapi.user.service;

import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.EmailCodeLoginCommandDTO;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.LoginPolicyDTO;
import com.gameapi.user.model.dto.LoginResultDTO;
import com.gameapi.user.model.dto.PhoneLoginCommandDTO;

/** 手机验证码登录与邮箱验证码登录。未注册不自动开户。 */
public final class CodeLoginService {

    private final UserLoginAccountStore loginAccountStore;
    private final VerifyCodeStore verifyCodeStore;
    private final VerifyCodeHasher hasher;
    private final LoginSessionService sessionService;

    /**
     * 构造验证码登录服务。
     *
     * @param loginAccountStore 登录身份存储
     * @param verifyCodeStore 验证码存储
     * @param hasher 令牌哈希器
     * @param sessionService 登录会话
     */
    public CodeLoginService(
            UserLoginAccountStore loginAccountStore,
            VerifyCodeStore verifyCodeStore,
            VerifyCodeHasher hasher,
            LoginSessionService sessionService) {
        this.loginAccountStore = loginAccountStore;
        this.verifyCodeStore = verifyCodeStore;
        this.hasher = hasher;
        this.sessionService = sessionService;
    }

    /**
     * 手机验证码登录。
     *
     * @param command 登录命令
     * @return 登录结果
     */
    public LoginResultDTO loginPhone(PhoneLoginCommandDTO command) {
        LoginPolicyDTO policy = requirePolicy(command.getPolicy());
        if (!policy.isPhoneLogin()) {
            throw LoginFaults.methodDisabled();
        }
        String targetKey = VerifyCodeNormalizer.requireTarget(
                VerifyCodeScene.PHONE_LOGIN, command.getPhone(), command.getCountryCode());
        consumeToken(command.getVerifyToken(), VerifyCodeScene.PHONE_LOGIN, targetKey);
        String[] parts = splitPhone(targetKey);
        LoginAccountDTO account =
                loginAccountStore.findLoginByPhone(parts[0], parts[1]).orElseThrow(LoginFaults::accountNotFound);
        return sessionService.complete(account, command.getDeviceId(), command.getPlatform());
    }

    /**
     * 邮箱验证码登录。密码锁定不影响本接口。
     *
     * @param command 登录命令
     * @return 登录结果
     */
    public LoginResultDTO loginEmailCode(EmailCodeLoginCommandDTO command) {
        LoginPolicyDTO policy = requirePolicy(command.getPolicy());
        if (!policy.isEmailCodeLogin()) {
            throw LoginFaults.methodDisabled();
        }
        String email = VerifyCodeNormalizer.requireTarget(VerifyCodeScene.EMAIL_LOGIN, command.getEmail(), null);
        consumeToken(command.getVerifyToken(), VerifyCodeScene.EMAIL_LOGIN, email);
        LoginAccountDTO account = loginAccountStore.findLoginByEmail(email).orElseThrow(LoginFaults::accountNotFound);
        return sessionService.complete(account, command.getDeviceId(), command.getPlatform());
    }

    private void consumeToken(String verifyToken, VerifyCodeScene scene, String targetKey) {
        if (verifyToken == null || verifyToken.isBlank()) {
            throw LoginFaults.tokenInvalid();
        }
        pingStore();
        boolean consumed =
                verifyCodeStore.consumeVerifyToken(hasher.hashToken(verifyToken.trim()), scene.name(), targetKey);
        if (!consumed) {
            throw LoginFaults.tokenInvalid();
        }
    }

    private void pingStore() {
        try {
            verifyCodeStore.ping();
        } catch (IllegalStateException ex) {
            throw LoginFaults.storeUnavailable(ex);
        }
    }

    private static LoginPolicyDTO requirePolicy(LoginPolicyDTO policy) {
        if (policy == null) {
            throw LoginFaults.methodDisabled();
        }
        return policy;
    }

    private static String[] splitPhone(String targetKey) {
        int split = targetKey.indexOf(':');
        return new String[] {targetKey.substring(0, split), targetKey.substring(split + 1)};
    }
}
