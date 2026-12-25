package com.gameapi.user.model.dto;

import com.gameapi.common.util.UtcTimes;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.Builder;
import lombok.Getter;

/** 一条账号限制记录。 */
@Getter
@Builder
public class UserRestrictionRecordDTO {

    /** 限制 ID。 */
    private final long restrictionId;

    /** 用户 ID。 */
    private final long userId;

    /** 限制类型。 */
    private final String restrictionType;

    /** 落库状态。 */
    private final int status;

    /** 原因。 */
    private final String reason;

    /** 备注，可空。 */
    private final String remark;

    /** 到期时间。 */
    private final LocalDateTime expireAt;

    /** 更新时间。 */
    private final LocalDateTime updatedAt;

    /**
     * 返回 UTC+0 到期时间。
     *
     * @return UTC ISO-8601 时间，到期时间为空时返回 null
     */
    public String expireAtUtc() {
        if (expireAt == null) {
            return null;
        }
        return UtcTimes.format(expireAt.toInstant(ZoneOffset.UTC));
    }

    /**
     * 判断限制类型是否匹配。
     *
     * @param typeName 类型名
     * @return 匹配时返回 true
     */
    public boolean typeIs(String typeName) {
        return restrictionType != null && restrictionType.equals(typeName);
    }
}
