package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 登录成功后的设备写入命令。 */
@Getter
@Builder
public class DeviceLoginCommandDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 设备号。 */
    private final String deviceId;

    /** 客户端平台。 */
    private final String platform;
}
