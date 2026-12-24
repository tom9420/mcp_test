package com.gameapi.boot.api.model.vo;

import lombok.Builder;
import lombok.Getter;

/** 绑定手机号响应。 */
@Getter
@Builder
public class PhoneBindVO {

    /** 绑定状态。 */
    private final String bindPhoneStatus;

    /** 回跳地址。 */
    private final String returnUrl;
}
