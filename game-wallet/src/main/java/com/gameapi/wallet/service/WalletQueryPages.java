package com.gameapi.wallet.service;

import com.gameapi.wallet.model.dto.TxPageDTO;
import java.util.List;

/** 组装只读查询分页结果。 */
final class WalletQueryPages {

    private WalletQueryPages() {
        // 禁止实例化。
    }

    /**
     * 返回空分页。
     *
     * @param page 页码
     * @param pageSize 每页条数
     * @param <T> 记录类型
     * @return 空分页
     */
    static <T> TxPageDTO<T> emptyPage(int page, int pageSize) {
        return pageOf(List.of(), 0L, page, pageSize);
    }

    /**
     * 对已排序列表做内存分页。
     *
     * @param items 全量记录
     * @param page 页码
     * @param pageSize 每页条数
     * @param <T> 记录类型
     * @return 分页
     */
    static <T> TxPageDTO<T> slice(List<T> items, int page, int pageSize) {
        int from = Math.min(WalletQueryWindow.offsetOf(page, pageSize), items.size());
        int to = Math.min(from + pageSize, items.size());
        return pageOf(items.subList(from, to), items.size(), page, pageSize);
    }

    /**
     * 组装分页。
     *
     * @param list 当前页记录
     * @param total 总条数
     * @param page 页码
     * @param pageSize 每页条数
     * @param <T> 记录类型
     * @return 分页
     */
    static <T> TxPageDTO<T> pageOf(List<T> list, long total, int page, int pageSize) {
        return TxPageDTO.<T>builder()
                .list(list)
                .total(total)
                .page(page)
                .pageSize(pageSize)
                .nextPage(WalletQueryWindow.nextPage(page, pageSize, total))
                .build();
    }
}
