package com.gameapi.boot.api.model.request;

import lombok.Getter;
import lombok.Setter;

/** 资金历史查询参数。 */
@Getter
@Setter
public class WalletTxQueryRequest {

    /** 币种。 */
    private String currency;

    /** 业务类型。 */
    private String type;

    /** 状态。 */
    private String status;

    /** UTC 日历日。 */
    private String date;

    /** 窗口起点。 */
    private String start;

    /** 窗口终点。 */
    private String end;

    /** 页码。 */
    private Integer page;

    /** 每页条数。 */
    private Integer pageSize;
}
