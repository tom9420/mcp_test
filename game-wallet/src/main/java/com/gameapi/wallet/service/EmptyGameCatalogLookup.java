package com.gameapi.wallet.service;

import java.util.List;
import java.util.Map;

/** 配置库不可用时的空目录查询。游戏名保持为空。 */
public final class EmptyGameCatalogLookup implements GameCatalogLookup {

    /**
     * 配置库不可用时不返回游戏 ID。
     *
     * @param gameName 游戏名
     * @param limit 返回上限
     * @return 空列表
     */
    @Override
    public List<Long> findIdsByName(String gameName, int limit) {
        return List.of();
    }

    /**
     * 配置库不可用时不返回游戏名。
     *
     * @param gameIds 游戏 ID
     * @return 空映射
     */
    @Override
    public Map<Long, String> findNamesByIds(List<Long> gameIds) {
        return Map.of();
    }
}
