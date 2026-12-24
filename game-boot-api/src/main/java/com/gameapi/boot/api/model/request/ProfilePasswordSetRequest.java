package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.LoginLimits;
import com.gameapi.user.constant.VerifyCodeLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 个人中心设置密码请求。 */
@Getter
@Setter
public class ProfilePasswordSetRequest {

    /** 邮箱验证码。 */
    @NotBlank
    @Size(max = VerifyCodeLimits.CODE_DIGITS)
    private String emailCode;

    /** 新密码。 */
    @NotBlank
    @Size(max = LoginLimits.PASSWORD_MAX_LENGTH)
    private String newPassword;

    /** 确认密码。 */
    @NotBlank
    @Size(max = LoginLimits.PASSWORD_MAX_LENGTH)
    private String confirmPassword;
}
