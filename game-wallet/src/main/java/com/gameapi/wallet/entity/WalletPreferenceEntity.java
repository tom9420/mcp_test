package com.gameapi.wallet.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * wallet_preference row.
 */
@Getter
@Setter
@TableName(WalletPreferenceEntity.TABLE_NAME)
public class WalletPreferenceEntity {

    public static final String TABLE_NAME = "wallet_preference";


    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;
    private String currentCurrency;
    private LocalDateTime updatedAt;
}
