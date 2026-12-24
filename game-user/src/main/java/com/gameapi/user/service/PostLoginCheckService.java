package com.gameapi.user.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.user.enums.BindRequiredLevel;
import com.gameapi.user.enums.PostLoginEntrySource;
import com.gameapi.user.enums.RegisterMethod;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.PostLoginCheckResultDTO;

/** 登录后弹窗判断。第一批固定不弹 KYC。 */
public final class PostLoginCheckService {

    /** 第一批 KYC 地址固定为空串。 */
    public static final String KYC_URL_EMPTY = "";

    private final UserLoginAccountStore loginAccountStore;

    /**
     * 构造弹窗判断服务。
     *
     * @param loginAccountStore 登录身份存储
     */
    public PostLoginCheckService(UserLoginAccountStore loginAccountStore) {
        this.loginAccountStore = loginAccountStore;
    }

    /**
     * 判断当前账号登录后弹窗。
     *
     * @param userId 当前用户
     * @param entrySource 入口来源
     * @return 弹窗结果
     */
    public PostLoginCheckResultDTO check(long userId, String entrySource) {
        PostLoginEntrySource source = PostLoginEntrySource.fromRaw(entrySource);
        if (source == null) {
            throw BindFaults.entrySourceInvalid();
        }
        LoginAccountDTO account = requireAccount(userId);
        BindRequiredLevel level = bindLevel(account, source);
        return PostLoginCheckResultDTO.builder()
                .kycPopup(false)
                .kycUrl(KYC_URL_EMPTY)
                .bindPhonePrompt(level != BindRequiredLevel.NONE)
                .bindRequiredLevel(level)
                .build();
    }

    private LoginAccountDTO requireAccount(long userId) {
        LoginAccountDTO account = loginAccountStore.findLoginById(userId).orElseThrow(LoginFaults::accountNotFound);
        if (account.getStatus() != AccountStatus.NORMAL.code()) {
            throw LoginFaults.accountDisabled();
        }
        return account;
    }

    private static BindRequiredLevel bindLevel(LoginAccountDTO account, PostLoginEntrySource source) {
        if (bound(account)) {
            return BindRequiredLevel.NONE;
        }
        RegisterMethod method = parseMethod(account.getRegisterMethod());
        if (method == RegisterMethod.OAUTH || method == RegisterMethod.PHONE) {
            return BindRequiredLevel.REQUIRED;
        }
        if (source.funds()) {
            return BindRequiredLevel.REQUIRED;
        }
        return BindRequiredLevel.OPTIONAL;
    }

    private static boolean bound(LoginAccountDTO account) {
        return account.getPhone() != null && !account.getPhone().isBlank();
    }

    private static RegisterMethod parseMethod(String raw) {
        if (raw == null || raw.isBlank()) {
            return RegisterMethod.INTERNAL;
        }
        try {
            return RegisterMethod.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            return RegisterMethod.INTERNAL;
        }
    }
}
