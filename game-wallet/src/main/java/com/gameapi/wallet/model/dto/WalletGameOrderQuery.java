package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 按用户与时间窗读取游戏注单的查询条件。 */
@Getter
@Builder
public class WalletGameOrderQuery {

    /** 用户 ID。 */
    private final long userId;

    /** 窗口起点，含。 */
    private final LocalDateTime startAt;

    /** 窗口终点，不含。 */
    private final LocalDateTime endAt;

    /** 限定游戏 ID，空表示不过滤。 */
    private final List<Long> gameIds;

    /** 读取上限。 */
    private final int limit;
}
