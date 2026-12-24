package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 异常处理记录。 */
@Getter
@Setter
@TableName("wallet_exception_action")
public class WalletExceptionActionEntity {

    /** 处理记录号。 */
    @TableId(value = "action_id", type = IdType.INPUT)
    private Long actionId;

    /** 异常单号。 */
    private Long exceptionId;

    /** 处理动作。 */
    private String action;

    /** 原因。 */
    private String reason;

    /** 操作员 ID。 */
    private Long operatorId;

    /** 处理状态。 */
    private String processStatus;

    /** 创建时间。 */
    private LocalDateTime createdAt;
}
