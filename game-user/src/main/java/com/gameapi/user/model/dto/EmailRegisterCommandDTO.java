package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 邮箱注册命令。 */
@Getter
@Builder
public class EmailRegisterCommandDTO {

    /** 邮箱。 */
    private final String email;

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
