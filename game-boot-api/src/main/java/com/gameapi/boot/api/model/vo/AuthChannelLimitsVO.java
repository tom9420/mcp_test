package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 单一验证码通道的频控。 */
@Getter
@Builder
public class AuthChannelLimitsVO {

    /** 账号每小时上限。 */
    private final int accountHourly;

    /** 账号每日上限。 */
    private final int accountDaily;

    /** IP 每小时上限。 */
    private final int ipHourly;

    /** 设备每小时上限。 */
    private final int deviceHourly;

    /** 冷却秒数。 */
    private final int cooldownSeconds;

    /** 有效期秒数。 */
    private final int ttlSeconds;

    /** 日满后不自动加次数。 */
    private final boolean dailyFullNoAutoIncrease;
}
