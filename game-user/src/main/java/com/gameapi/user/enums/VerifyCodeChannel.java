package com.gameapi.user.enums;

/** 验证码投递通道。短信与邮箱独立计数。 */
public enum VerifyCodeChannel {
    /** 短信通道。 */
    SMS,
    /** 邮箱通道。 */
    EMAIL
}
