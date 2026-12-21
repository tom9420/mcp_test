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
@TableName("wallet_preference")
public class WalletPreferenceEntity {

    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;
    private String currentCurrency;
    private LocalDateTime updatedAt;
}
