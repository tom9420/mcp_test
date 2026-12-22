package com.gameapi.wallet.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 钱包账户表行。复合主键为 user_id + currency。 */
@Getter
@Setter
@TableName(WalletAccountEntity.TABLE_NAME)
public class WalletAccountEntity {

    /** 逻辑表名。 */
    public static final String TABLE_NAME = "wallet_account";

    /** 用户 ID。 */
    private Long userId;

    /** 币种代码。 */
    private String currency;

    /** 可用余额，最小单位。 */
    private Long available;

    /** 冻结余额，最小单位。 */
    private Long frozen;

    /** 乐观锁版本。 */
    private Long version;

    /** 账户状态。 */
    private Integer status;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
