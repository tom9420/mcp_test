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

    /** 展示状态过滤，空表示不过滤。 */
    private final String status;

    /** 偏移量。 */
    private final int offset;

    /** 读取条数。 */
    private final int limit;
}
