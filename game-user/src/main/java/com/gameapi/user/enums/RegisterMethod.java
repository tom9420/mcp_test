package com.gameapi.user.enums;

/** 用户注册方式。 */
public enum RegisterMethod {
    /** 手机号注册。 */
    PHONE,
    /** 邮箱注册。 */
    EMAIL,
    /** 内部造数。 */
    INTERNAL,
    /** 第三方首次登录创建。 */
    OAUTH
}
