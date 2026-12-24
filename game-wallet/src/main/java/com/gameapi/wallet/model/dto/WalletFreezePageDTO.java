package com.gameapi.wallet.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 内部冻结查询结果。 */
@Getter
@Builder
public class WalletFreezePageDTO {

    /** 当前页明细。 */
    private final List<WalletFreezeItemDTO> list;

    /** 过滤后总数。 */
    private final long total;

    /** 当前 SC frozen 合计，两位小数。 */
    private final String internalFreeze;
}
