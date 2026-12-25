package com.gameapi.user.service;

import com.gameapi.common.enums.AccountStatus;
import com.gameapi.user.enums.BindPhoneStatus;
import com.gameapi.user.model.dto.DeviceLoginCommandDTO;
import com.gameapi.user.model.dto.LoginAccountDTO;
import com.gameapi.user.model.dto.LoginResultDTO;
import com.gameapi.user.model.dto.LoginUserInfoDTO;

/** 登录成功后写设备并签发 Token。 */
public final class LoginSessionService {

    private final UserStore userStore;
    private final UserLoginAccountStore loginAccountStore;
    private final LoginStore loginStore;
    private final AccessTokenService accessTokenService;
    private final UserLoginRestrictionGuard loginRestrictionGuard;

    /**
     * 构造登录会话服务。
     *
     * @param userStore 用户存储
     * @param loginAccountStore 登录身份存储
     * @param loginStore 登录存储
     * @param accessTokenService Token 服务
     * @param loginRestrictionGuard 登录限制守卫
     */
    public LoginSessionService(
            UserStore userStore,
            UserLoginAccountStore loginAccountStore,
            LoginStore loginStore,
            AccessTokenService accessTokenService,
            UserLoginRestrictionGuard loginRestrictionGuard) {
        this.userStore = userStore;
        this.loginAccountStore = loginAccountStore;
        this.loginStore = loginStore;
        this.accessTokenService = accessTokenService;
        this.loginRestrictionGuard = loginRestrictionGuard;
    }

    /**
     * 校验账户可登录后写设备并签发 Token。
     *
     * @param account 登录账户
     * @param deviceId 设备号
     * @param platform 客户端平台
     * @return 登录结果
     */
    public LoginResultDTO complete(LoginAccountDTO account, String deviceId, String platform) {
        requireActive(account);
        loginRestrictionGuard.requireLoginAllowed(account.getUserId());
        loginStore.upsertDevice(DeviceLoginCommandDTO.builder()
                .userId(account.getUserId())
                .deviceId(deviceId)
                .platform(platform)
                .build());
        boolean passwordSet = userStore.findPasswordHash(account.getUserId()).isPresent();
        return LoginResultDTO.builder()
                .token(accessTokenService.issue(account.getUserId()))
                .bindPhoneStatus(bindStatus(account))
                .userInfo(LoginUserInfoDTO.builder()
                        .userId(account.getUserId())
                        .passwordSet(passwordSet)
                        .phoneMasked(LoginMasker.phone(account.getPhone()))
                        .emailMasked(LoginMasker.email(account.getEmail()))
                        .build())
                .build();
    }

    /**
     * 读取登录账户，不存在则失败。
     *
     * @param userId 用户 ID
     * @return 登录账户
     */
    public LoginAccountDTO requireAccount(long userId) {
        return loginAccountStore.findLoginById(userId).orElseThrow(LoginFaults::accountNotFound);
    }

    private static void requireActive(LoginAccountDTO account) {
        if (account.getStatus() != AccountStatus.NORMAL.code()) {
            throw LoginFaults.accountDisabled();
        }
    }

    private static BindPhoneStatus bindStatus(LoginAccountDTO account) {
        if (account.getPhone() == null || account.getPhone().isBlank()) {
            return BindPhoneStatus.UNBOUND;
        }
        return BindPhoneStatus.BOUND;
    }
}
