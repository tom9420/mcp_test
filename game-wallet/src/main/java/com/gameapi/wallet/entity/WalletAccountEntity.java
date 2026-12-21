package com.gameapi.wallet.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * wallet_account row. Composite key is user_id + currency.
 */
@Getter
@Setter
@TableName(WalletAccountEntity.TABLE_NAME)
public class WalletAccountEntity {

    public static final String TABLE_NAME = "wallet_account";


    private Long userId;
    private String currency;
    private Long available;
    private Long frozen;
    private Long version;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
