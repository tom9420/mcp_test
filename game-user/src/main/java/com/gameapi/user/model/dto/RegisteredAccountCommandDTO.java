package com.gameapi.user.model.dto;

import com.gameapi.user.enums.RegisterMethod;
import lombok.Builder;
import lombok.Getter;

/** 公开注册写入用户库的身份。 */
@Getter
@Builder
public class RegisteredAccountCommandDTO {

    /** 注册方式。 */
    private final RegisterMethod registerMethod;

    /** 规范化国家码，邮箱注册为空。 */
    private final String countryCode;

    /** 规范化手机号，邮箱注册为空。 */
    private final String phone;

    /** 规范化邮箱，手机号注册为空。 */
    private final String email;

    /** 注册时协议版本。 */
    private final String agreementVersion;

    /** 注册 IP。 */
    private final String registerIp;

    /**
     * 是否为手机号注册。
     *
     * @return 手机号注册时返回 true
     */
    public boolean phoneMethod() {
        return registerMethod == RegisterMethod.PHONE;
    }

    /**
     * 返回注册方式名称。
     *
     * @return 注册方式名称
     */
    public String methodName() {
        return registerMethod.name();
    }
}
