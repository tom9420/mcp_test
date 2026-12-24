package com.gameapi.boot.api.model.request;

import com.gameapi.admin.constant.WalletAdminLimits;
import com.gameapi.common.enums.WalletCurrency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** 人工调账请求。 */
@Getter
@Setter
public class AdminWalletAdjustRequest {

    /** 用户 ID。 */
    @NotNull
    @Positive
    private Long userId;

    /** 币种。 */
    @NotNull
    private WalletCurrency currency;

    /** 动作：加款、扣款、冻结、解冻。 */
    @NotBlank
    private String action;

    /** 金额。 */
    @NotNull
    private BigDecimal amount;

    /** 原因。 */
    @NotBlank
    @Size(max = WalletAdminLimits.ADJUST_REASON_MAX)
    private String reason;

    /** 解冻时必填的人工冻结单号。 */
    private Long holdId;
}
