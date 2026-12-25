package com.gameapi.wallet.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * 分页查询结果。
 *
 * @param <T> 列表元素类型
 */
@Getter
@Builder
public class TxPageDTO<T> {

    /** 当前页数据。 */
    private final List<T> list;

    /** 总条数。 */
    private final long total;

    /** 当前页码。 */
    private final int page;

    /** 每页条数。 */
    private final int pageSize;

    /** 下一页页码，没有下一页时为空。 */
    private final Integer nextPage;
}
