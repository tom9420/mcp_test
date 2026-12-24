package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.LoginLimits;
import com.gameapi.user.constant.VerifyCodeLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 设置或找回邮箱密码请求。 */
@Getter
@Setter
public class EmailPasswordSetRequest {

    private static final int SOURCE_MAX_LENGTH = 16;

    /** 邮箱。 */
    @NotBlank
    @Size(max = VerifyCodeLimits.EMAIL_MAX_LENGTH)
    private String email;

    /** 一次性校验令牌。 */
    @NotBlank
    @Size(max = LoginLimits.VERIFY_TOKEN_MAX_LENGTH)
    private String verifyToken;

    /** 新密码。 */
    @NotBlank
    @Size(max = LoginLimits.PASSWORD_MAX_LENGTH)
    private String newPassword;

    /** 确认密码。 */
    @NotBlank
    @Size(max = LoginLimits.PASSWORD_MAX_LENGTH)
    private String confirmPassword;

    /** 来源：profile 或 reset。 */
    @NotBlank
    @Size(max = SOURCE_MAX_LENGTH)
    private String source;
}
