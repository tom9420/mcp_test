package com.gameapi.boot.api.model.request;

import com.gameapi.admin.constant.WalletAdminLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 异常账务处理请求。 */
@Getter
@Setter
public class AdminWalletExceptionProcessRequest {

    /** 异常单号。 */
    @NotNull
    @Positive
    private Long exceptionId;

    /** 处理动作。 */
    @NotBlank
    private String action;

    /** 原因。 */
    @NotBlank
    @Size(max = WalletAdminLimits.AUDIT_REASON_MAX)
    private String reason;
}
