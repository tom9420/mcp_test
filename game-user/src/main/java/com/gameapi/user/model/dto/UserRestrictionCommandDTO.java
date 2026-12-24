package com.gameapi.user.model.dto;

import com.gameapi.user.enums.UserRestrictionStatus;
import com.gameapi.user.enums.UserRestrictionType;
import lombok.Builder;
import lombok.Getter;

/** 施加或解除账号限制的规范化命令。 */
@Getter
@Builder
public class UserRestrictionCommandDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 限制类型。 */
    private final UserRestrictionType restrictionType;

    /** 施加或解除。 */
    private final UserRestrictionStatus status;

    /** 原因。 */
    private final String reason;

    /** 有效秒数，解除时可空。 */
    private final Long durationSeconds;

    /** 备注，可空。 */
    private final String remark;

    /** 操作员 ID。 */
    private final long operatorId;

    /**
     * 返回限制类型名。
     *
     * @return 类型名，类型为空时返回 null
     */
    public String typeName() {
        return restrictionType == null ? null : restrictionType.name();
    }

    /**
     * 判断本次动作是否为解除。
     *
     * @return 解除时返回 true
     */
    public boolean lifted() {
        return status == UserRestrictionStatus.LIFTED;
    }
}
