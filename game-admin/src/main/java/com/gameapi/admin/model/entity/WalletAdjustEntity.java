package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 人工调账单。 */
@Getter
@Setter
@TableName("wallet_adjust")
public class WalletAdjustEntity {

    /** 调账单号。 */
    @TableId(value = "adjust_id", type = IdType.INPUT)
    private Long adjustId;

    /** 用户 ID。 */
    private Long userId;

    /** 币种。 */
    private String currency;

    /** 动作。 */
    private String action;

    /** 最小单位金额。 */
    private Long amount;

    /** 原因。 */
    private String reason;

    /** 状态。 */
    private Integer status;

    /** 操作员 ID。 */
    private Long operatorId;

    /** 冻结或解冻目标 hold。 */
    private Long holdId;

    /** 流水 ID。 */
    private Long ledgerId;

    /** 请求幂等键。 */
    private String idemKey;

    /** 资金幂等键。 */
    private String fundsIdemKey;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
