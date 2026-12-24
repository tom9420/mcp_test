package com.gameapi.boot.api.service;

import com.gameapi.admin.model.dto.AuthConfigSnapshotDTO;
import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.user.model.dto.EmailCodeLoginCommandDTO;
import com.gameapi.user.model.dto.EmailPasswordLoginCommandDTO;
import com.gameapi.user.model.dto.LoginPolicyDTO;
import com.gameapi.user.model.dto.LoginResultDTO;
import com.gameapi.user.model.dto.OauthLoginCommandDTO;
import com.gameapi.user.model.dto.PhoneLoginCommandDTO;
import com.gameapi.user.service.CodeLoginService;
import com.gameapi.user.service.OauthLoginService;
import com.gameapi.user.service.PasswordLoginService;
import lombok.RequiredArgsConstructor;

/** 编排公开登录并读取已发布配置。登录不开钱包。 */
@RequiredArgsConstructor
public class AuthLoginService {

    private final CodeLoginService codeLoginService;
    private final PasswordLoginService passwordLoginService;
    private final OauthLoginService oauthLoginService;
    private final AuthConfigService authConfigService;

    /**
     * 手机验证码登录。
     *
     * @param command 登录命令
     * @param platform 客户端平台
     * @param deviceId 设备号
     * @return 登录结果
     */
    public LoginResultDTO loginPhone(PhoneLoginCommandDTO command, String platform, String deviceId) {
        return codeLoginService.loginPhone(PhoneLoginCommandDTO.builder()
                .phone(command.getPhone())
                .countryCode(command.getCountryCode())
                .verifyToken(command.getVerifyToken())
                .deviceId(deviceId)
                .platform(platform)
                .policy(policy(platform))
                .build());
    }

    /**
     * 邮箱验证码登录。
     *
     * @param command 登录命令
     * @param platform 客户端平台
     * @param deviceId 设备号
     * @return 登录结果
     */
    public LoginResultDTO loginEmailCode(EmailCodeLoginCommandDTO command, String platform, String deviceId) {
        return codeLoginService.loginEmailCode(EmailCodeLoginCommandDTO.builder()
                .email(command.getEmail())
                .verifyToken(command.getVerifyToken())
                .deviceId(deviceId)
                .platform(platform)
                .policy(policy(platform))
                .build());
    }

    /**
     * 邮箱密码登录。
     *
     * @param command 登录命令
     * @param platform 客户端平台
     * @param deviceId 设备号
     * @return 登录结果
     */
    public LoginResultDTO loginEmailPassword(EmailPasswordLoginCommandDTO command, String platform, String deviceId) {
        return passwordLoginService.login(EmailPasswordLoginCommandDTO.builder()
                .email(command.getEmail())
                .password(command.getPassword())
                .deviceId(deviceId)
                .platform(platform)
                .policy(policy(platform))
                .build());
    }

    /**
     * 第三方登录。
     *
     * @param command 登录命令
     * @param platform 客户端平台
     * @param deviceId 设备号
     * @return 登录结果
     */
    public LoginResultDTO loginOauth(OauthLoginCommandDTO command, String platform, String deviceId) {
        return oauthLoginService.login(OauthLoginCommandDTO.builder()
                .provider(command.getProvider())
                .authCode(command.getAuthCode())
                .token(command.getToken())
                .state(command.getState())
                .codeVerifier(command.getCodeVerifier())
                .deviceId(deviceId)
                .platform(platform)
                .policy(policy(platform))
                .build());
    }

    private LoginPolicyDTO policy(String platform) {
        AuthConfigSnapshotDTO snapshot = authConfigService.readPublished(platform);
        return LoginPolicyDTO.builder()
                .phoneLogin(snapshot.isPhoneLogin())
                .emailCodeLogin(snapshot.isEmailCodeLogin())
                .emailPasswordLogin(snapshot.isEmailPasswordLogin())
                .googleLogin(snapshot.isGoogleLogin())
                .facebookLogin(snapshot.isFacebookLogin())
                .xLogin(snapshot.isXLogin())
                .tiktokLogin(snapshot.isTiktokLogin())
                .appleLogin(snapshot.isAppleLogin())
                .passwordFailLockCount(snapshot.getPasswordFailLockCount())
                .passwordFailLockMinutes(snapshot.getPasswordFailLockMinutes())
                .passwordDailyUnlockCycles(snapshot.getPasswordDailyUnlockCycles())
                .build();
    }
}
