package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 后台用户详情可用余额。不含内部冻结。 */
@Getter
@Builder
public class AdminUserWalletVO {

    /** 可用 GC。 */
    private final String gcBalance;

    /** 可用 SC。 */
    private final String scBalance;
}
