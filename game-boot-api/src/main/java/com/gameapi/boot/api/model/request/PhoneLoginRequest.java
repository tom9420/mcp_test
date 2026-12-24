package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.LoginLimits;
import com.gameapi.user.constant.VerifyCodeLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 手机验证码登录请求。 */
@Getter
@Setter
public class PhoneLoginRequest {

    private static final int COUNTRY_MAX = 8;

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
    @Size(max = LoginLimits.VERIFY_TOKEN_MAX_LENGTH)
    private String verifyToken;
}
