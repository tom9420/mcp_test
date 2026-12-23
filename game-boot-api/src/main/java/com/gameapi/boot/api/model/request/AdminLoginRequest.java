package com.gameapi.boot.api.model.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** 后台登录请求。 */
@Getter
@Setter
public class AdminLoginRequest {

    /** 登录名。 */
    @NotBlank
    private String loginName;

    /** 明文密码。 */
    @NotBlank
    private String password;
}
