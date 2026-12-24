package com.gameapi.user.model.dto;

import com.gameapi.user.enums.OauthProvider;
import lombok.Builder;
import lombok.Getter;

/** 第三方首次登录创建账号命令。不写入第三方邮箱。 */
@Getter
@Builder
public class OauthAccountCommandDTO {

    /** 提供方。 */
    private final OauthProvider provider;

    /** 平台用户 ID。 */
    private final String providerUserId;

    /**
     * 返回提供方。
     *
     * @return 提供方
     */
    public OauthProvider currentProvider() {
        return provider;
    }

    /**
     * 返回提供方编码。
     *
     * @return 提供方名称
     */
    public String providerCode() {
        return provider.name();
    }

    /**
     * 返回平台用户 ID。
     *
     * @return 平台用户 ID
     */
    public String platformUserId() {
        return providerUserId;
    }
}
