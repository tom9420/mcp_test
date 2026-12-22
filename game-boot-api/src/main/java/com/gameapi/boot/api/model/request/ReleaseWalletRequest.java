package com.gameapi.boot.api.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameapi.boot.api.constant.WalletJsonFields;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 内部释放 Locked SC 请求。{@code user_id} 用于分片路由。 */
@Getter
@Setter
public class ReleaseWalletRequest {

    /** 用户 ID。 */
    @NotNull
    @Positive
    @JsonProperty(WalletJsonFields.USER_ID)
    private Long userId;

    /** 冻结单号。 */
    @NotNull
    @Positive
    @JsonProperty(WalletJsonFields.HOLD_ID)
    private Long holdId;

    /** 释放金额。 */
    @NotNull
    private BigDecimal amount;

    /** 释放原因。 */
    @NotBlank
    private String reason;

    /** 幂等键。 */
    @NotBlank
    @JsonProperty(WalletJsonFields.IDEMPOTENCY_KEY)
    private String idempotencyKey;
}
