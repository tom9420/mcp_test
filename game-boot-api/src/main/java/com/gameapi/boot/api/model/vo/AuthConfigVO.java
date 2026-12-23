package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** C 端登录注册配置。 */
@Getter
@Builder
public class AuthConfigVO {

    /** 配置版本。 */
    private final int configVersion;

    /** 登录注册方式开关。 */
    private final AuthMethodsVO authMethods;

    /** 验证码频控。 */
    private final AuthLimitsVO limits;

    /** 当前协议版本。 */
    private final String agreementVersion;

    /** 固定只读规则。 */
    private final AuthFixedRulesVO fixedRules;
}
