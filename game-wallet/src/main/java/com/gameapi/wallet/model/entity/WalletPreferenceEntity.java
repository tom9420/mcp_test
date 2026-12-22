package com.gameapi.wallet.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 钱包偏好表行。 */
@Getter
@Setter
@TableName(WalletPreferenceEntity.TABLE_NAME)
public class WalletPreferenceEntity {

    /** 逻辑表名。 */
    public static final String TABLE_NAME = "wallet_preference";

    /** 用户 ID。 */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /** 当前展示币种。 */
    private String currentCurrency;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
