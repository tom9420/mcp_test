package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.RegisterLimits;
import com.gameapi.user.constant.VerifyCodeLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 邮箱注册请求。不接收密码。 */
@Getter
@Setter
public class EmailRegisterRequest {

    private static final int PASSWORD_MAX = 64;

    /** 邮箱。 */
    @NotBlank
    @Size(max = VerifyCodeLimits.EMAIL_MAX_LENGTH)
    private String email;

    /** 一次性校验令牌。 */
    @NotBlank
    @Size(max = RegisterLimits.VERIFY_TOKEN_MAX_LENGTH)
    private String verifyToken;

    /** 是否勾选协议。 */
    @NotNull
    private Boolean agreementAccepted;

    /** 协议版本。 */
    @NotBlank
    @Size(max = RegisterLimits.AGREEMENT_MAX_LENGTH)
    private String agreementVersion;

    /** 公开注册禁止提交的密码。 */
    @Size(max = PASSWORD_MAX)
    private String password;
}
