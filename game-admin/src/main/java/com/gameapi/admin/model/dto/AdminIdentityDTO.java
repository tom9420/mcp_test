package com.gameapi.admin.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 当前后台身份。 */
@Getter
@Builder
public class AdminIdentityDTO {

    /** 操作员 ID。 */
    private final long operatorId;

    /** 登录名。 */
    private final String loginName;

    /** 角色码。 */
    private final String roleCode;

    /** 当前权限码。 */
    private final List<String> permissions;
}
