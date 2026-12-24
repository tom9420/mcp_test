package com.gameapi.user.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 第三方授权码换票所需的官方地址与环境变量名。 */
@Getter
@Builder
public class OauthExchangeSpecDTO {

    /** 官方换票地址。 */
    private final String tokenUrl;

    /** 客户端 ID 或等价标识。 */
    private final String clientId;

    /** 客户端密钥环境变量名。 */
    private final String secretKey;

    /** 回调地址环境变量名。 */
    private final String redirectKey;

    /** 换票响应中的令牌字段。 */
    private final String tokenField;

    /** 换票表单中的客户端标识字段，含前导 {@code &} 与 {@code =}。 */
    private final String clientForm;
}
