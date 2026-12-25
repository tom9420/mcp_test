package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 钱包配置项。 */
@Getter
@Builder
public class AdminWalletConfigItemVO {

    /** 配置键。 */
    private final String configKey;

    /** 当前值。 */
    private final String value;

    /** 值类型。 */
    private final String valueType;

    /** 是否固定只读。 */
    private final boolean readonly;

    /** 配置版本。 */
    private final int configVersion;
}
