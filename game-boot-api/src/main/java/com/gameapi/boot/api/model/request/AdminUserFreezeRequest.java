package com.gameapi.boot.api.model.request;

import lombok.Getter;
import lombok.Setter;

/** 内部冻结查询参数。 */
@Getter
@Setter
public class AdminUserFreezeRequest {

    /** 用户 ID。 */
    private Long userId;

    /** 锁定中或已释放。 */
    private String status;

    /** 窗口起点，UTC ISO-8601。 */
    private String start;

    /** 窗口终点，UTC ISO-8601。 */
    private String end;

    /** 页码。 */
    private Integer page;

    /** 每页条数。 */
    private Integer pageSize;
}
