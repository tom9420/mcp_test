package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 登录注册设置或找回邮箱密码命令。 */
@Getter
@Builder
public class EmailPasswordSetCommandDTO {

    /** 邮箱。 */
    private final String email;

    /** 一次性校验令牌。 */
    private final String verifyToken;

    /** 新密码。 */
    private final String newPassword;

    /** 确认密码。 */
    private final String confirmPassword;

    /** 来源：profile 或 reset。 */
    private final String source;

    /** 当前登录用户，reset 时为 0。 */
    private final long userId;

    /** 已发布规则。 */
    private final PasswordPolicyDTO policy;
}
