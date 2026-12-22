package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 角色权限保存结果。 */
@Getter
@Builder
public class AdminRoleSavedDTO {

    /** 角色 ID。 */
    private final long roleId;
}
