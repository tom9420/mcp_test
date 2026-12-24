package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 登录查找用的账户身份。不含密码材料。 */
@Getter
@Builder
public class LoginAccountDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 账户状态。 */
    private final int status;

    /** 规范化国家码，可空。 */
    private final String countryCode;

    /** 规范化手机号，可空。 */
    private final String phone;

    /** 小写邮箱，可空。 */
    private final String email;

    /** 注册方式，可空。 */
    private final String registerMethod;
}
