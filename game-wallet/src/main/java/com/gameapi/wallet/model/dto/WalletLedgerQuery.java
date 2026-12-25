package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 按用户与时间窗读取流水的查询条件。 */
@Getter
@Builder
public class WalletLedgerQuery {

    /** 用户 ID。 */
    private final long userId;

    /** 窗口起点，含。 */
    private final LocalDateTime startAt;

    /** 窗口终点，不含。 */
    private final LocalDateTime endAt;

    /** 币种，空表示不过滤。 */
    private final String currency;

    /** 业务类型，空表示不过滤。 */
    private final String bizType;

    /** 偏移量。 */
    private final int offset;

    /** 读取条数。 */
    private final int limit;
}
