package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 后台登录响应。 */
@Getter
@Builder
public class AdminLoginVO {

    /** 操作员 ID。 */
    private final long operatorId;

    /** 后台 JWT。 */
    private final String token;

    /** 角色码。 */
    private final String roleCode;
}
