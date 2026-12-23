package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 发送验证码响应。 */
@Getter
@Builder
public class AuthCodeSendVO {

    /** 本次发码请求号。 */
    private final String codeRequestId;

    /** 冷却秒数。 */
    private final int cooldownSeconds;
}
