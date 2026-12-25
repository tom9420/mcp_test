package com.gameapi.boot.api.model.vo;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * 分页响应。
 *
 * @param <T> 列表元素类型
 */
@Getter
@Builder
public class TxPageVO<T> {

    /** 当前页数据。 */
    private final List<T> list;

    /** 总条数。 */
    private final long total;

    /** 当前页码。 */
    private final int page;

    /** 每页条数。 */
    private final int pageSize;

    /** 下一页页码。 */
    private final Integer nextPage;
}
