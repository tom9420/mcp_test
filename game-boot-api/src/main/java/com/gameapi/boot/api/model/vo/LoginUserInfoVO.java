package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 登录成功后的脱敏用户信息。 */
@Getter
@Builder
public class LoginUserInfoVO {

    /** 用户 ID。 */
    private final long userId;

    /** 是否已设置密码。 */
    private final boolean passwordSet;

    /** 脱敏手机号。 */
    private final String phoneMasked;

    /** 脱敏邮箱。 */
    private final String emailMasked;
}
