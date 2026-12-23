package com.gameapi.boot.api.model.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** 登录注册配置发布请求。 */
@Getter
@Setter
public class AdminAuthConfigSaveRequest {

    /** 配置键。 */
    @NotBlank
    private String configKey;

    /** 配置值。 */
    @NotBlank
    private String value;

    /** 变更原因。 */
    private String reason;
}
