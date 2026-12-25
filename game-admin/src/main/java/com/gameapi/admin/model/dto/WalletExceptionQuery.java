package com.gameapi.admin.model.dto;

import lombok.Builder;
import lombok.Getter;

/** 异常队列游标查询条件。 */
@Getter
@Builder
public class WalletExceptionQuery {

    /** 状态过滤，空表示不过滤。 */
    private final Integer status;

    /** 用户过滤，空表示不过滤。 */
    private final Long userId;

    /** 上一页最后一条异常单号，空表示从头开始。 */
    private final Long lastId;

    /** 页大小。 */
    private final int pageSize;
}
