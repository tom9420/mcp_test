package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 游戏结算单查询投影。 */
@Getter
@Setter
public class GameSettleOrderRow {

    /** 结算单 ID。 */
    private Long settleId;

    /** 对应回调单 ID。 */
    private Long txOrderId;

    /** 用户 ID。 */
    private Long userId;

    /** 三方局号。 */
    private String vendorRoundId;

    /** 结算类型。 */
    private String settleType;

    /** 金额最小单位。 */
    private Long amount;

    /** 状态。 */
    private Integer status;

    /** 关联流水 ID，零金额可空。 */
    private Long walletLedgerId;

    /** 创建时间。 */
    private LocalDateTime createdAt;
}
