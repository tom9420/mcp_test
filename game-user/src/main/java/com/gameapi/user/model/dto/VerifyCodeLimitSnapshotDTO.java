package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 发码校验读取的已发布频控与开关快照。 */
@Getter
@Builder
public class VerifyCodeLimitSnapshotDTO {

    /** 手机号注册开关。 */
    private final boolean phoneRegister;

    /** 手机验证码登录开关。 */
    private final boolean phoneLogin;

    /** 邮箱注册开关。 */
    private final boolean emailRegister;

    /** 邮箱验证码登录开关。 */
    private final boolean emailCodeLogin;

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

    /** 短信日满后不自动加次数。读取后仍按 UTC+0 日切，不提前恢复。 */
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

    /** 邮箱日满后不自动加次数。读取后仍按 UTC+0 日切，不提前恢复。 */
    private final boolean emailDailyFullNoAutoIncrease;

    /** 验证码错误作废次数。 */
    private final int codeFailInvalidateCount;
}
