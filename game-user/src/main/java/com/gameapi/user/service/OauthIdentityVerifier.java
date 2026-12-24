package com.gameapi.user.service;

import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.model.dto.OauthVerifyCommandDTO;

/** 向第三方平台校验授权码或令牌，取出稳定的平台用户 ID。 */
public interface OauthIdentityVerifier {

    /**
     * 校验第三方凭据。
     *
     * @param command 校验命令
     * @return 平台身份
     */
    OauthIdentityDTO verify(OauthVerifyCommandDTO command);
}
