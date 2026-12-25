package com.gameapi.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gameapi.user.enums.UserRestrictionStatus;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** 账号限制表行。 */
@Getter
@Setter
@TableName("user_restriction")
public class UserRestrictionEntity {

    /** 限制 ID。 */
    @TableId(value = "restriction_id", type = IdType.INPUT)
    private Long restrictionId;

    /** 用户 ID。 */
    private Long userId;

    /** 限制类型。 */
    private String restrictionType;

    /** 落库状态。 */
    private Integer status;

    /** 原因。 */
    private String reason;

    /** 备注，可空。 */
    private String remark;

    /** 到期时间。 */
    private LocalDateTime expireAt;

    /** 操作员 ID。 */
    private Long operatorId;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;

    /**
     * 判断当前行在给定时刻是否仍有效。
     *
     * @param now 当前 UTC 时间
     * @return 有效时返回 true
     */
    public boolean effectiveAt(LocalDateTime now) {
        return status != null
                && status == UserRestrictionStatus.ACTIVE.code()
                && expireAt != null
                && expireAt.isAfter(now);
    }

    /**
     * 计算已保存的限制时长秒数。
     *
     * @return 秒数，时间缺失时返回 0
     */
    public long storedDurationSeconds() {
        if (updatedAt == null || expireAt == null) {
            return 0L;
        }
        return Duration.between(updatedAt, expireAt).getSeconds();
    }

    /**
     * 判断原因是否与给定文本相同。
     *
     * @param expected 期望原因
     * @return 相同时返回 true
     */
    public boolean reasonEquals(String expected) {
        return reason != null && reason.equals(expected);
    }
}
