package com.gameapi.wallet.model.dto;

import lombok.Getter;
import lombok.Setter;

/** 资金事务内锁定的账户行。 */
@Getter
@Setter
public class WalletAccountLockRow {

    /** 用户 ID。 */
    private Long userId;

    /** 币种。 */
    private String currency;

    /** 可用余额。 */
    private Long available;

    /** 冻结余额。 */
    private Long frozen;

    /** 账户状态。 */
    private Integer status;
}
