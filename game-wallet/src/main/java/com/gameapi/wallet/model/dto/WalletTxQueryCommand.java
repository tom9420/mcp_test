package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 资金历史查询命令。 */
@Getter
@Builder
public class WalletTxQueryCommand {

    /** 当前用户。 */
    private final long userId;

    /** 币种。 */
    private final String currency;

    /** 业务类型。 */
    private final String type;

    /** 状态。 */
    private final String status;

    /** UTC 日历日。 */
    private final String date;

    /** 窗口起点。 */
    private final String start;

    /** 窗口终点。 */
    private final String end;

    /** 页码。 */
    private final Integer page;

    /** 每页条数。 */
    private final Integer pageSize;
}
