package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 第三方校验后的稳定身份。邮箱只用于展示，不用于合并账号。 */
@Getter
@Builder
public class OauthIdentityDTO {

    /** 平台用户 ID。 */
    private final String providerUserId;

    /** 第三方返回的邮箱，可空。不参与账号匹配。 */
    private final String email;
}
