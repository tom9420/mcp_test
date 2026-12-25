package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.BankCardLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 银行卡更换申请请求。 */
@Getter
@Setter
public class BankCardReplaceRequest {

    /** 当前银行卡 ID。 */
    @NotBlank
    @Size(max = BankCardLimits.CARD_ID_MAX_LENGTH)
    private String bankCardId;

    /** 更换原因。 */
    @NotBlank
    @Size(max = BankCardLimits.REASON_MAX_LENGTH)
    private String reason;
}
