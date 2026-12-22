package com.gameapi.admin.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 后台操作员表行。 */
@Getter
@Setter
@TableName("admin_operator")
public class AdminOperatorEntity {

    /** 操作员 ID。 */
    @TableId(value = "operator_id", type = IdType.INPUT)
    private Long operatorId;

    /** 登录名。 */
    private String loginName;

    /** 密码哈希。 */
    private String passwordHash;

    /** 密码算法。 */
    private String passwordAlgo;

    /** 账号状态。 */
    private Integer status;

    /** 连续失败次数。 */
    private Integer failedCount;

    /** 锁定截止时间。 */
    private LocalDateTime lockedUntil;

    /** Token 版本。 */
    private Integer tokenVersion;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
