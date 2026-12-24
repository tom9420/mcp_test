package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.LoginLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 第三方登录请求。平台只读 Header。 */
@Getter
@Setter
public class OauthLoginRequest {

    private static final int PROVIDER_MAX = 16;

    /** 提供方。 */
    @NotBlank
    @Size(max = PROVIDER_MAX)
    private String provider;

    /** 授权码，可空。 */
    @Size(max = LoginLimits.OAUTH_SECRET_MAX_LENGTH)
    private String authCode;

    /** 平台令牌，可空。 */
    @Size(max = LoginLimits.OAUTH_SECRET_MAX_LENGTH)
    private String token;

    /** 授权码流程的一次性 state，可空。 */
    @Size(max = LoginLimits.OAUTH_STATE_MAX_LENGTH)
    private String state;

    /** 授权码流程的 PKCE code_verifier，可空。 */
    @Size(max = LoginLimits.OAUTH_VERIFIER_MAX_LENGTH)
    private String codeVerifier;
}
