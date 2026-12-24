package com.gameapi.boot.api.model.vo;

import com.gameapi.wallet.model.dto.WalletFreezeItemDTO;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 内部冻结查询结果。 */
@Getter
@Builder
public class AdminUserFreezeVO {

    /** 当前页明细。 */
    private final List<WalletFreezeItemDTO> list;

    /** 总数。 */
    private final long total;

    /** 当前 SC frozen 合计。 */
    private final String internalFreeze;
}
