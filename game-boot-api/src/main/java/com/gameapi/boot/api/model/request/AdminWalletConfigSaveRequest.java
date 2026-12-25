package com.gameapi.boot.api.model.request;

import com.gameapi.admin.constant.WalletAdminLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 钱包配置发布请求。 */
@Getter
@Setter
public class AdminWalletConfigSaveRequest {

    /** 配置键。 */
    @NotBlank
    private String configKey;

    /** 配置值。 */
    @NotBlank
    @Size(max = WalletAdminLimits.CONFIG_VALUE_MAX)
    private String value;

    /** 变更原因。 */
    @Size(max = WalletAdminLimits.AUDIT_REASON_MAX)
    private String reason;
}
