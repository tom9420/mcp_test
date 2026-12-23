package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 手机号注册命令。 */
@Getter
@Builder
public class PhoneRegisterCommandDTO {

    /** 手机号。 */
    private final String phone;

    /** 国家码。 */
    private final String countryCode;

    /** 一次性校验令牌。 */
    private final String verifyToken;

    /** 是否勾选协议。 */
    private final Boolean agreementAccepted;

    /** 客户端提交的协议版本。 */
    private final String agreementVersion;

    /** 请求中的密码，公开注册必须为空。 */
    private final String password;

    /** 注册 IP。 */
    private final String registerIp;

    /** 已发布注册策略。 */
    private final RegisterPolicyDTO policy;
}
