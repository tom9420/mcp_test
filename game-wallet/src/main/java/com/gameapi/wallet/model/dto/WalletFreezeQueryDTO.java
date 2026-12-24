package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 单个用户分片内的冻结明细查询。 */
@Getter
@Builder
public class WalletFreezeQueryDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 窗口起点。 */
    private final LocalDateTime startAt;

    /** 窗口终点，不含。 */
    private final LocalDateTime endAt;
}
