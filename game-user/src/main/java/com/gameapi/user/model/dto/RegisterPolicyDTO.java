package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 注册时读取的已发布开关与协议版本。 */
@Getter
@Builder
public class RegisterPolicyDTO {

    /** 手机号注册开关。 */
    private final boolean phoneRegister;

    /** 邮箱注册开关。 */
    private final boolean emailRegister;

    /** 当前已发布协议版本。 */
    private final String agreementVersion;

    /** 注册必须勾选协议。 */
    private final boolean registerMustAcceptAgreement;
}
