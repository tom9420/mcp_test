package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.AdminUserLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 施加或解除账号限制。 */
@Getter
@Setter
public class AdminUserStatusUpdateRequest {

    /** 用户 ID。 */
    @NotNull
    private Long userId;

    /** 限制类型。 */
    @NotBlank
    private String restrictionType;

    /** 施加或解除。 */
    @NotBlank
    private String status;

    /** 原因。 */
    @NotBlank
    @Size(max = AdminUserLimits.TEXT_MAX_LENGTH)
    private String reason;

    /** 有效秒数，施加时必填。 */
    private Long duration;

    /** 备注。 */
    @Size(max = AdminUserLimits.TEXT_MAX_LENGTH)
    private String remark;
}
