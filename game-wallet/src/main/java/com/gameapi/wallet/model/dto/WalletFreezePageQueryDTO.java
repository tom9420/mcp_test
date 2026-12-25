package com.gameapi.wallet.model.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 内部冻结分页查询。 */
@Getter
@Builder
public class WalletFreezePageQueryDTO {

    /** 用户 ID。 */
    private final long userId;

    /** 过滤状态，可空。 */
    private final String status;

    /** 窗口起点。 */
    private final LocalDateTime startAt;

    /** 窗口终点。 */
    private final LocalDateTime endAt;

    /** 页码。 */
    private final int page;

    /** 每页条数。 */
    private final int pageSize;
}
