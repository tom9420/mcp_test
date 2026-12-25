package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 第三方资金回调单查询投影。不含厂商交易号。 */
@Getter
@Setter
public class VendorTxOrderRow {

    /** 回调单 ID。 */
    private Long txOrderId;

    /** 用户 ID。 */
    private Long userId;

    /** 游戏 ID。 */
    private Long gameId;

    /** 三方局号。 */
    private String vendorRoundId;

    /** 动作。 */
    private String action;

    /** 币种。 */
    private String currency;

    /** 金额最小单位。 */
    private Long amount;

    /** 状态。 */
    private Integer status;

    /** 关联流水 ID，零金额可空。 */
    private Long walletLedgerId;

    /** 创建时间。 */
    private LocalDateTime createdAt;
}
