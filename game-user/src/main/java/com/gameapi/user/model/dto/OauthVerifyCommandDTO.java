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
