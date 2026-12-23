package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.RegisterLimits;
import com.gameapi.user.constant.VerifyCodeLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 手机号注册请求。不接收密码。 */
@Getter
@Setter
public class PhoneRegisterRequest {

    private static final int COUNTRY_MAX = 8;

    private static final int PASSWORD_MAX = 64;

    /** 手机号。 */
    @NotBlank
    @Size(max = VerifyCodeLimits.PHONE_MAX_DIGITS)
    private String phone;

    /** 国家码。 */
    @NotBlank
    @Size(max = COUNTRY_MAX)
    private String countryCode;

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
