package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 角色权限保存响应。 */
@Getter
@Builder
public class AdminRoleSavedVO {

    /** 角色 ID。 */
    private final long roleId;
}
