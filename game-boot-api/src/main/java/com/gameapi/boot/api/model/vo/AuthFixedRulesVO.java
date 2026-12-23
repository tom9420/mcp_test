package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 登录注册固定只读规则。 */
@Getter
@Builder
public class AuthFixedRulesVO {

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
