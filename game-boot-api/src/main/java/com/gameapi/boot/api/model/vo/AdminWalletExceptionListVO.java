package com.gameapi.boot.api.model.vo;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 异常账务队列查询响应。 */
@Getter
@Builder
public class AdminWalletExceptionListVO {

    /** 异常列表。 */
    private final List<AdminWalletExceptionItemVO> items;

    /** 本页最后一条异常单号，供下一页游标使用。 */
    private final Long lastId;
}
