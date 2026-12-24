package com.gameapi.boot.api.support;

import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.model.dto.OauthVerifyCommandDTO;
import com.gameapi.user.service.OauthIdentityVerifier;
import com.gameapi.user.service.OauthLoginFaults;

/** 测试用可控第三方校验替身。 */
public final class ControllableOauthIdentityVerifier implements OauthIdentityVerifier {

    private boolean fail;
    private String providerUserId = "oauth-user-1";
    private String email;

    /** 恢复默认成功身份。 */
    public void reset() {
        fail = false;
        providerUserId = "oauth-user-1";
        email = null;
    }

    /**
     * 指定下一次校验失败。
     *
     * @param nextFail 失败时为 true
     */
    public void setFail(boolean nextFail) {
        this.fail = nextFail;
    }

    /**
     * 指定平台用户 ID。
     *
     * @param nextProviderUserId 平台用户 ID
     */
    public void setProviderUserId(String nextProviderUserId) {
        this.providerUserId = nextProviderUserId;
    }

    /**
     * 指定第三方返回邮箱。该邮箱不参与账号匹配。
     *
     * @param nextEmail 邮箱
     */
    public void setEmail(String nextEmail) {
        this.email = nextEmail;
    }

    @Override
    public OauthIdentityDTO verify(OauthVerifyCommandDTO command) {
        if (fail || command == null) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return OauthIdentityDTO.builder()
                .providerUserId(providerUserId)
                .email(email)
                .build();
    }
}
