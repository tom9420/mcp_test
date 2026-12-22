package com.gameapi.boot.api.model.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** 内部创建用户请求。 */
@Getter
@Setter
public class CreateInternalUserRequest {

    /** 登录名。 */
    @NotBlank
    private String loginName;

    /** 明文密码，可空。 */
    private String password;
}
