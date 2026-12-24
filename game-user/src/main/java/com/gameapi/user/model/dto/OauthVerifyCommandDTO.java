package com.gameapi.user.model.dto;

import com.gameapi.user.enums.OauthProvider;
import lombok.Builder;
import lombok.Getter;

/** 第三方身份校验命令。 */
@Getter
@Builder
public class OauthVerifyCommandDTO {

    /** 提供方。 */
    private final OauthProvider provider;

    /** 授权码，可空。 */
    private final String authCode;

    /** 平台令牌，可空。 */
    private final String token;

    /** 授权码流程的一次性 state，可空。 */
    private final String state;

    /** 授权码流程的 PKCE code_verifier，可空。 */
    private final String codeVerifier;

    /** 客户端平台。 */
    private final String platform;

    /**
     * 返回当前提供方。
     *
     * @return 提供方，可空
     */
    public OauthProvider currentProvider() {
        return provider;
    }
}
