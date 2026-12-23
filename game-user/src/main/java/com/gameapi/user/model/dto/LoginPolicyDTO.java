package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 当前已发布的登录开关与密码锁定规则。 */
@Getter
@Builder
public class LoginPolicyDTO {

    /** 手机验证码登录开关。 */
    private final boolean phoneLogin;

    /** 邮箱验证码登录开关。 */
    private final boolean emailCodeLogin;

    /** 邮箱密码登录开关。 */
    private final boolean emailPasswordLogin;

    /** Google 登录开关。 */
    private final boolean googleLogin;

    /** Facebook 登录开关。 */
    private final boolean facebookLogin;

    /** X 登录开关。 */
    private final boolean xLogin;

    /** TikTok 登录开关。 */
    private final boolean tiktokLogin;

    /** Apple 登录开关，已按平台裁剪。 */
    private final boolean appleLogin;

    /** 密码连续错误锁定次数。 */
    private final int passwordFailLockCount;

    /** 密码锁定分钟数。 */
    private final int passwordFailLockMinutes;

    /** 每日自动解锁周期。 */
    private final int passwordDailyUnlockCycles;
}
