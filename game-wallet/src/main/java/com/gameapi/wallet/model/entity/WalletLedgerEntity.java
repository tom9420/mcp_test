package com.gameapi.wallet.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 钱包流水表行。 */
@Getter
@Setter
@TableName(WalletLedgerEntity.TABLE_NAME)
public class WalletLedgerEntity {

    /** 逻辑表名。 */
    public static final String TABLE_NAME = "wallet_ledger";

    /** 流水 ID。 */
    @TableId(value = "ledger_id", type = IdType.INPUT)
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

    /** 变动后冻结余额。 */
    private Long frozenAfter;

    /** 创建时间。 */
    private LocalDateTime createdAt;
}
