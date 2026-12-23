package com.gameapi.user.model.dto;

import com.gameapi.user.enums.BindPhoneStatus;
import lombok.Builder;
import lombok.Getter;

/** 登录成功结果。 */
@Getter
@Builder
public class LoginResultDTO {

    /** 访问 Token。 */
    private final String token;

    /** 脱敏用户信息。 */
    private final LoginUserInfoDTO userInfo;

    /** 手机号绑定状态。非第三方登录也可返回。 */
    private final BindPhoneStatus bindPhoneStatus;
}
