package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 资金历史查询投影。不含冻结余额与幂等键。 */
@Getter
@Setter
public class WalletLedgerRow {

    /** 流水 ID。 */
    private Long ledgerId;

    /** 用户 ID。 */
    private Long userId;

    /** 币种。 */
    private String currency;

    /** 业务类型。 */
    private String bizType;

    /** 业务单号。 */
    private String bizId;

    /** 资金方向。 */
    private Integer direction;

    /** 金额最小单位。 */
    private Long amount;

    /** 变动后可用余额。 */
    private Long availableAfter;

    /** 创建时间。 */
    private LocalDateTime createdAt;
}
