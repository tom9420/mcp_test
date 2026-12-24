package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.LoginLimits;
import com.gameapi.user.constant.VerifyCodeLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 邮箱密码登录请求。 */
@Getter
@Setter
public class EmailPasswordLoginRequest {

    /** 邮箱。 */
    @NotBlank
    @Size(max = VerifyCodeLimits.EMAIL_MAX_LENGTH)
    private String email;

    /** 明文密码。 */
    @NotBlank
    @Size(max = LoginLimits.PASSWORD_MAX_LENGTH)
    private String password;
}
