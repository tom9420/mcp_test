package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.LoginLimits;
import com.gameapi.user.constant.VerifyCodeLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 邮箱验证码登录请求。 */
@Getter
@Setter
public class EmailCodeLoginRequest {

    /** 邮箱。 */
    @NotBlank
    @Size(max = VerifyCodeLimits.EMAIL_MAX_LENGTH)
    private String email;

    /** 一次性校验令牌。 */
    @NotBlank
    @Size(max = LoginLimits.VERIFY_TOKEN_MAX_LENGTH)
    private String verifyToken;
}
