package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 钱包配置发布结果。 */
@Getter
@Builder
public class WalletConfigSavedDTO {

    /** 是否发布成功。 */
    private final boolean publishResult;

    /** 配置键。 */
    private final String configKey;

    /** 发布后的值。 */
    private final String value;

    /** 发布后的配置版本。 */
    private final int configVersion;
}
