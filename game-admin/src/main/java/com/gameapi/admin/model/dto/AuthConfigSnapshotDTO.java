package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 当前已发布的登录注册配置快照。 */
@Getter
@Builder
public class AuthConfigSnapshotDTO {

    /** 配置版本。 */
    private final int configVersion;

    /** 协议版本。 */
    private final String agreementVersion;

    /** 手机号注册。 */
    private final boolean phoneRegister;

    /** 手机验证码登录。 */
    private final boolean phoneLogin;

    /** 邮箱注册。 */
    private final boolean emailRegister;

    /** 邮箱验证码登录。 */
    private final boolean emailCodeLogin;

    /** 邮箱密码登录。 */
    private final boolean emailPasswordLogin;

    /** Google 登录。 */
    private final boolean googleLogin;

    /** Facebook 登录。 */
    private final boolean facebookLogin;

    /** X 登录。 */
    private final boolean xLogin;

    /** TikTok 登录。 */
    private final boolean tiktokLogin;

    /** Apple 登录，已按平台裁剪。 */
    private final boolean appleLogin;

    /** 短信账号每小时上限。 */
    private final int smsAccountHourly;

    /** 短信账号每日上限。 */
    private final int smsAccountDaily;

    /** 短信 IP 每小时上限。 */
    private final int smsIpHourly;

    /** 短信设备每小时上限。 */
    private final int smsDeviceHourly;

    /** 短信冷却秒数。 */
    private final int smsCooldownSeconds;

    /** 短信有效期秒数。 */
    private final int smsTtlSeconds;

    /** 短信日满后不自动加次数。 */
    private final boolean smsDailyFullNoAutoIncrease;

    /** 邮箱账号每小时上限。 */
    private final int emailAccountHourly;

    /** 邮箱账号每日上限。 */
    private final int emailAccountDaily;

    /** 邮箱 IP 每小时上限。 */
    private final int emailIpHourly;

    /** 邮箱设备每小时上限。 */
    private final int emailDeviceHourly;

    /** 邮箱冷却秒数。 */
    private final int emailCooldownSeconds;

    /** 邮箱有效期秒数。 */
    private final int emailTtlSeconds;

    /** 邮箱日满后不自动加次数。 */
    private final boolean emailDailyFullNoAutoIncrease;

    /** 手机号注册不采集密码。 */
    private final boolean phoneRegisterNoPassword;

    /** 邮箱注册不强制密码。 */
    private final boolean emailRegisterPasswordOptional;

    /** 未注册手机号不自动注册。 */
    private final boolean phoneLoginNoAutoRegister;

    /** 密码最小长度。 */
    private final int passwordMinLength;

    /** 密码最大长度。 */
    private final int passwordMaxLength;

    /** 密码须含字母和数字。 */
    private final boolean passwordRequireLetterAndDigit;

    /** 密码连续错误锁定次数。 */
    private final int passwordFailLockCount;

    /** 密码锁定分钟数。 */
    private final int passwordFailLockMinutes;

    /** 每日自动解锁周期。 */
    private final int passwordDailyUnlockCycles;

    /** 密码锁定不影响验证码登录。 */
    private final boolean passwordLockDoesNotAffectCodeLogin;

    /** 验证码错误作废次数。 */
    private final int codeFailInvalidateCount;

    /** 注册必须勾选协议。 */
    private final boolean registerMustAcceptAgreement;
}
