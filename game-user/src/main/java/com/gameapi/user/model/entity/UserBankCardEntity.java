package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 用户当前绑定银行卡。密文列不进入 C 端查询。 */
@Getter
@Setter
@TableName("user_bank_card")
public class UserBankCardEntity {

    /** 银行卡 ID。 */
    @TableId(value = "bank_card_id", type = IdType.INPUT)
    private Long bankCardId;

    /** 用户 ID。 */
    private Long userId;

    /** 持卡人密文。 */
    private String holderCipher;

    /** 持卡人脱敏值。 */
    private String holderMasked;

    /** 银行名。 */
    private String bankName;

    /** Routing 密文。 */
    private String routingCipher;

    /** Routing 末四位。 */
    private String routingLast4;

    /** 账号密文。 */
    private String accountCipher;

    /** 账号末四位。 */
    private String accountLast4;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
