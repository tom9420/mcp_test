package com.gameapi.common.enums;

/** 设置或找回邮箱密码的稳定结果码。 */
public enum PasswordApiCodes implements ApiCode {
    /** 新密码不符合已发布规则。 */
    PASSWORD_RULE_INVALID,
    /** 两次输入的密码不一致。 */
    PASSWORD_CONFIRM_MISMATCH,
    /** 设密或找回的校验令牌无效、过期、已使用或场景目标不匹配。 */
    PASSWORD_TOKEN_INVALID,
    /** 设密来源非法。 */
    PASSWORD_SOURCE_INVALID,
    /** 当前账号未绑定邮箱。 */
    PASSWORD_EMAIL_REQUIRED,
    /** 请求邮箱与当前账号已绑定邮箱不一致。 */
    PASSWORD_EMAIL_MISMATCH
}
