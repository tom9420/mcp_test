package com.gameapi.boot.api.model.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** 内部开通钱包请求。 */
@Getter
@Setter
public class OpenWalletRequest {

    /** 用户 ID。 */
    @NotNull
    @Positive
    private Long userId;
}
