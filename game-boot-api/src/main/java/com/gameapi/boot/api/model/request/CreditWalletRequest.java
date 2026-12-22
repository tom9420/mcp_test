package com.gameapi.boot.api.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameapi.boot.api.constant.WalletJsonFields;
import com.gameapi.common.enums.WalletCurrency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 内部入账或扣减请求。 */
@Getter
@Setter
public class CreditWalletRequest {

    /** 用户 ID。 */
    @NotNull
    @Positive
    @JsonProperty(WalletJsonFields.USER_ID)
    private Long userId;

    /** 币种。 */
    @NotNull
    private WalletCurrency currency;

    /** 金额。 */
    @NotNull
    private BigDecimal amount;

    /** 来源单号。 */
    @NotBlank
    @JsonProperty(WalletJsonFields.SOURCE_ID)
    private String sourceId;

    /** 幂等键。 */
    @NotBlank
    @JsonProperty(WalletJsonFields.IDEMPOTENCY_KEY)
    private String idempotencyKey;
}
