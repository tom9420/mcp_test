package com.gameapi.user.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.user.enums.BindPhoneStatus;
import com.gameapi.user.enums.VerifyCodeScene;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.PhoneBindCommandDTO;
import com.gameapi.user.model.dto.PhoneBindResultDTO;

/** 已登录用户首次绑定手机号。 */
public final class PhoneBindService {

    private final UserLoginAccountStore loginAccountStore;
    private final VerifyCodeStore verifyCodeStore;
    private final VerifyCodeHasher hasher;

    /**
     * 构造绑定服务。
     *
     * @param loginAccountStore 登录身份存储
     * @param verifyCodeStore 验证码存储
     * @param hasher 令牌哈希器
     */
    public PhoneBindService(
            UserLoginAccountStore loginAccountStore, VerifyCodeStore verifyCodeStore, VerifyCodeHasher hasher) {
        this.loginAccountStore = loginAccountStore;
        this.verifyCodeStore = verifyCodeStore;
        this.hasher = hasher;
    }

    /**
     * 绑定手机号。
     *
     * @param command 绑定命令
     * @return 绑定结果
     */
    public PhoneBindResultDTO bind(PhoneBindCommandDTO command) {
        String targetKey = VerifyCodeNormalizer.requireTarget(
                VerifyCodeScene.PHONE_BIND, command.getPhone(), command.getCountryCode());
        String returnUrl = BindReturnUrl.normalize(command.getReturnUrl());
        LoginAccountDTO account = requireAccount(command.getUserId());
        requireUnbound(account);
        consumeToken(command.getVerifyToken(), targetKey);
        String[] parts = splitPhone(targetKey);
        loginAccountStore.bindPhone(account.getUserId(), parts[0], parts[1]);
        return PhoneBindResultDTO.builder()
                .bindPhoneStatus(BindPhoneStatus.BOUND)
                .returnUrl(returnUrl)
                .build();
    }

    private LoginAccountDTO requireAccount(long userId) {
        LoginAccountDTO account = loginAccountStore.findLoginById(userId).orElseThrow(LoginFaults::accountNotFound);
        if (account.getStatus() != AccountStatus.NORMAL.code()) {
            throw LoginFaults.accountDisabled();
        }
        return account;
    }

    private static void requireUnbound(LoginAccountDTO account) {
        if (account.getPhone() != null && !account.getPhone().isBlank()) {
            throw BindFaults.alreadyBound();
        }
    }

    private void consumeToken(String verifyToken, String targetKey) {
        if (verifyToken == null || verifyToken.isBlank()) {
            throw BindFaults.tokenInvalid();
        }
        pingStore();
        boolean consumed = verifyCodeStore.consumeVerifyToken(
                hasher.hashToken(verifyToken.trim()), VerifyCodeScene.PHONE_BIND.name(), targetKey);
        if (!consumed) {
            throw BindFaults.tokenInvalid();
        }
    }

    private void pingStore() {
        try {
            verifyCodeStore.ping();
        } catch (IllegalStateException ex) {
            throw BindFaults.storeUnavailable(ex);
        }
    }

    private static String[] splitPhone(String targetKey) {
        int split = targetKey.indexOf(':');
        return new String[] {targetKey.substring(0, split), targetKey.substring(split + 1)};
    }
}
