package com.gameapi.boot.api.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 登录注册配置发布请求。 */
@Getter
@Setter
public class AdminAuthConfigSaveRequest {

    /** 原因最大长度，对齐审计表 `reason` 列。 */
    public static final int REASON_MAX_LENGTH = 255;

    /** 配置键。 */
    @NotBlank
    private String configKey;

    /** 配置值。 */
    @NotBlank
    private String value;

    /** 变更原因。 */
    @Size(max = REASON_MAX_LENGTH)
    private String reason;
}
