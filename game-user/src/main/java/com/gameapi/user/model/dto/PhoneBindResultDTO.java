package com.gameapi.user.model.dto;

import com.gameapi.user.enums.BindPhoneStatus;
import lombok.Builder;
import lombok.Getter;

/** 绑定手机号结果。 */
@Getter
@Builder
public class PhoneBindResultDTO {

    /** 绑定状态。 */
    private final BindPhoneStatus bindPhoneStatus;

    /** 回跳地址。 */
    private final String returnUrl;
}
