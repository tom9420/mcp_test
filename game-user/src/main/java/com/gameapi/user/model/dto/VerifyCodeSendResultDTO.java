package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 发码成功结果。不含验证码明文。 */
@Getter
@Builder
public class VerifyCodeSendResultDTO {

    /** 本次发码请求号。 */
    private final String codeRequestId;

    /** 冷却秒数。 */
    private final int cooldownSeconds;
}
