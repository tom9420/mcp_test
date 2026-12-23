package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 邮箱注册响应。 */
@Getter
@Builder
public class EmailRegisterVO {

    /** 访问 Token。 */
    private final String token;

    /** 用户 ID。 */
    private final long userId;

    /** 是否已设置密码。注册后固定为 false。 */
    private final boolean passwordSet;
}
