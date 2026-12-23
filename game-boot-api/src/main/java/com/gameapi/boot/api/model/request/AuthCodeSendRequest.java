package com.gameapi.boot.api.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 发送验证码请求。 */
@Getter
@Setter
public class AuthCodeSendRequest {

    private static final int SCENE_MAX = 32;

    private static final int TARGET_MAX = 128;

    private static final int COUNTRY_MAX = 8;

    /** 业务场景。 */
    @NotBlank
    @Size(max = SCENE_MAX)
    private String scene;

    /** 手机号或邮箱。 */
    @NotBlank
    @Size(max = TARGET_MAX)
    private String target;

    /** 国家码，短信必填。 */
    @Size(max = COUNTRY_MAX)
    private String countryCode;
}
