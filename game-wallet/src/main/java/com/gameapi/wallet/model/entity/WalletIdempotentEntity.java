package com.gameapi.wallet.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 钱包幂等单表行。 */
@Getter
@Setter
@TableName(WalletIdempotentEntity.TABLE_NAME)
public class WalletIdempotentEntity {

    /** 逻辑表名。 */
    public static final String TABLE_NAME = "wallet_idempotent";

    /** 幂等单 ID。 */
    @TableId(value = "id", type = IdType.INPUT)
    private Long id;

    /** 用户 ID。 */
    private Long userId;

    /** 幂等键。 */
    private String idemKey;

    /** 业务类型。 */
    private String bizType;

    /** 业务单号。 */
    private String bizId;

    /** 币种。 */
    private String currency;

    /** 金额最小单位。 */
    private Long amount;

    /** 资金方向。 */
    private Integer direction;

    /** 处理状态。 */
    private Integer status;

    /** 流水 ID，零元可空。 */
    private Long ledgerId;

    /** 结果码或释放关联的 hold ID。 */
    private String resultCode;

    /** 释放原因。 */
    private String reason;

    /** 成功后的可用余额。 */
    private Long availableAfter;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
