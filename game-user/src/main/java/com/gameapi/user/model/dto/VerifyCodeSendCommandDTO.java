package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 发码命令。 */
@Getter
@Builder
public class VerifyCodeSendCommandDTO {

    /** 场景。 */
    private final String scene;

    /** 手机号或邮箱。 */
    private final String target;

    /** 国家码，短信必填。 */
    private final String countryCode;

    /** 设备号，来自 Header。 */
    private final String deviceId;

    /** 客户端 IP。 */
    private final String clientIp;

    /** 客户端平台。 */
    private final String platform;

    /** 当前用户 ID，未登录为 0。 */
    private final long userId;
}
