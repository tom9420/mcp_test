package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 内部创建用户后的传输对象。 */
@Getter
@Builder
public class UserCreatedDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 登录名。 */
    private final String loginName;

    /** 是否已设置密码。 */
    private final boolean passwordSet;
}
