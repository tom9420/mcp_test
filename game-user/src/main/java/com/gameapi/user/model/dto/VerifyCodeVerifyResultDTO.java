package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 校验成功结果。 */
@Getter
@Builder
public class VerifyCodeVerifyResultDTO {

    /** 一次性校验令牌。 */
    private final String verifyToken;
}
