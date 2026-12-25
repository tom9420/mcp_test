package com.gameapi.boot.api.model.request;

import lombok.Getter;
import lombok.Setter;

/** 个人中心交易记录查询参数。 */
@Getter
@Setter
public class UserTxQueryRequest {

    /** 记录类型。 */
    private String type;

    /** 状态。 */
    private String status;

    /** 游戏大类。 */
    private String gameCategory;

    /** 游戏名。 */
    private String gameName;

    /** 窗口起点。 */
    private String start;

    /** 窗口终点。 */
    private String end;

    /** 页码。 */
    private Integer page;

    /** 每页条数。 */
    private Integer pageSize;
}
