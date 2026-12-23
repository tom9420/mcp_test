package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 登录注册配置发布响应。 */
@Getter
@Builder
public class AdminAuthConfigSavedVO {

    /** 是否发布成功。 */
    private final boolean result;

    /** 配置键。 */
    private final String configKey;

    /** 发布后的值。 */
    private final String value;

    /** 发布后的配置版本。 */
    private final int configVersion;
}
