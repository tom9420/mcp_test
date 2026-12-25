package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 银行卡更换申请。本表不保存账号或 Routing。 */
@Getter
@Setter
@TableName("user_bank_card_replace")
public class UserBankCardReplaceEntity {

    /** 申请 ID。 */
    @TableId(value = "replace_id", type = IdType.INPUT)
    private Long replaceId;

    /** 用户 ID。 */
    private Long userId;

    /** 当前银行卡 ID。 */
    private Long bankCardId;

    /** 更换原因。 */
    private String reason;

    /** 申请状态。 */
    private String status;

    /** 审核中时等于用户 ID。 */
    private Long pendingUserId;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
