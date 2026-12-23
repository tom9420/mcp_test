package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 密码登录锁定行。 */
@Getter
@Setter
@TableName("user_password_lock")
public class UserPasswordLockEntity {

    /** 用户 ID。 */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /** 当前周期失败次数。 */
    private Integer failCount;

    /** 锁定截止 UTC 时间。 */
    private LocalDateTime lockedUntil;

    /** UTC+0 自然日。 */
    private LocalDate utcDay;

    /** 当日已开启的自动解锁周期数。 */
    private Integer unlockCycleCount;

    /** 更新时间。 */
    private LocalDateTime updatedAt;
}
