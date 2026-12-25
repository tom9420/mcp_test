package com.gameapi.wallet.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 个人中心交易记录查询命令。 */
@Getter
@Builder
public class UserTxQueryCommand {

    /** 当前用户。 */
    private final long userId;

    /** 记录类型。 */
    private final String type;

    /** 状态。 */
    private final String status;

    /** 游戏大类。 */
    private final String gameCategory;

    /** 游戏名。 */
    private final String gameName;

    /** 窗口起点。 */
    private final String start;

    /** 窗口终点。 */
    private final String end;

    /** 页码。 */
    private final Integer page;

    /** 每页条数。 */
    private final Integer pageSize;
}
