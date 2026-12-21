package com.gameapi.boot.api.web;

import lombok.Builder;
import lombok.Getter;

/** 内部创建用户响应。 */
@Getter
@Builder
public class CreatedUserVO {

    /** 用户 ID。 */
    private final long userId;

    /** 登录名。 */
    private final String loginName;

    /** 是否已设置密码。 */
    private final boolean passwordSet;
}
