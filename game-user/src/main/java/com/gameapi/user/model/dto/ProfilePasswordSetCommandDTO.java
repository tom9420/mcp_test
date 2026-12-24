package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 个人中心设置密码命令。 */
@Getter
@Builder
public class ProfilePasswordSetCommandDTO {

    /** 当前登录用户。 */
    private final long userId;

    /** 邮箱验证码。 */
    private final String emailCode;

    /** 新密码。 */
    private final String newPassword;

    /** 确认密码。 */
    private final String confirmPassword;

    /** 已发布规则。 */
    private final PasswordPolicyDTO policy;
}
