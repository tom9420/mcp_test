package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 登录注册方式开关。 */
@Getter
@Builder
public class AuthMethodsVO {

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

    /** Apple 登录。仅 iOS 且开关打开时为 true。 */
    private final boolean appleLogin;
}
