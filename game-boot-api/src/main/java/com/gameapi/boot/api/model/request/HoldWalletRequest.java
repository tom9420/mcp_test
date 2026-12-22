package com.gameapi.boot.api.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameapi.boot.api.constant.WalletJsonFields;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 内部冻结 SC 请求。 */
@Getter
@Setter
public class HoldWalletRequest {

    /** 用户 ID。 */
    @NotNull
    @Positive
    @JsonProperty(WalletJsonFields.USER_ID)
    private Long userId;

    /** 金额。 */
    @NotNull
    private BigDecimal amount;

    /** Redeem 订单号。 */
    @NotBlank
    @JsonProperty(WalletJsonFields.REDEEM_ORDER_ID)
    private String redeemOrderId;
}
