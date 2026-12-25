package com.gameapi.boot.api.model.request;

import com.gameapi.user.constant.BankCardLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 首次绑定银行卡请求。默认 toString 不含字段值。 */
@Getter
@Setter
public class BankCardBindRequest {

    /** 持卡人。 */
    @NotBlank
    @Size(max = BankCardLimits.HOLDER_MAX_LENGTH)
    private String holder;

    /** 银行名。 */
    @NotBlank
    @Size(max = BankCardLimits.BANK_NAME_MAX_LENGTH)
    private String bankName;

    /** 9 位 Routing。 */
    @NotBlank
    @Size(max = BankCardLimits.ROUTING_LENGTH)
    private String routingNumber;

    /** 银行账号。 */
    @NotBlank
    @Size(max = BankCardLimits.ACCOUNT_MAX_LENGTH)
    private String accountNumber;
}
