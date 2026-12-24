package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 已发布的密码规则与验证码作废次数。 */
@Getter
@Builder
public class PasswordPolicyDTO {

    /** 最小长度。 */
    private final int passwordMinLength;

    /** 最大长度。 */
    private final int passwordMaxLength;

    /** 是否必须同时包含字母和数字。 */
    private final boolean passwordRequireLetterAndDigit;

    /** 同一验证码版本错误作废次数。 */
    private final int codeFailInvalidateCount;
}
