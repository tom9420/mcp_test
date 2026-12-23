package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 校验验证码命令。 */
@Getter
@Builder
public class VerifyCodeVerifyCommandDTO {

    /** 场景。 */
    private final String scene;

    /** 手机号或邮箱。 */
    private final String target;

    /** 国家码，短信必填。 */
    private final String countryCode;

    /** 用户提交的验证码。 */
    private final String code;

    /** 发码请求号。 */
    private final String codeRequestId;

    /** 客户端平台。 */
    private final String platform;
}
