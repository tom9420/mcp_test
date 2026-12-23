package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 后台审计日志行。 */
@Getter
@Setter
@TableName("admin_audit_log")
public class AdminAuditLogEntity {

    /** 审计 ID。 */
    @TableId(value = "audit_id", type = IdType.INPUT)
    private Long auditId;

    /** 操作员 ID。 */
    private Long operatorId;

    /** 动作。 */
    private String action;

    /** 原因。 */
    private String reason;

    /** 变更前值。 */
    private String beforeValue;

    /** 变更后值。 */
    private String afterValue;

    /** 创建时间。 */
    private LocalDateTime createdAt;
}
