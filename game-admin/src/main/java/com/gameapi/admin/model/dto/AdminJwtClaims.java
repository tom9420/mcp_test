package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 后台 JWT 载荷。只证明身份，不含权限。 */
@Getter
@Builder
public class AdminJwtClaims {

    /** 操作员 ID。 */
    private final long operatorId;

    /** Token 版本。 */
    private final int tokenVersion;
}
