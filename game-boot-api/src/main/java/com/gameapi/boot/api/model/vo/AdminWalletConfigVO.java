package com.gameapi.boot.api.model.vo;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 钱包配置读取响应。 */
@Getter
@Builder
public class AdminWalletConfigVO {

    /** 配置项列表。 */
    private final List<AdminWalletConfigItemVO> items;

    /** 当前配置版本。 */
    private final int configVersion;
}
