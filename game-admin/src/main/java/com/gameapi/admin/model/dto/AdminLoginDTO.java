package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 后台登录结果。 */
@Getter
@Builder
public class AdminLoginDTO {

    /** 操作员 ID。 */
    private final long operatorId;

    /** 后台 JWT。 */
    private final String token;

    /** 角色码。 */
    private final String roleCode;
}
