package com.gameapi.wallet.service;

import java.util.List;
import java.util.Map;

/** 按游戏 ID 或名称读取目录。实现放在配置库一侧，钱包模块不跨库 JOIN。 */
public interface GameCatalogLookup {

    /**
     * 按游戏名精确查找游戏 ID。
     *
     * @param gameName 游戏名
     * @param limit 返回上限
     * @return 游戏 ID，没有匹配时为空列表
     */
    List<Long> findIdsByName(String gameName, int limit);

    /**
     * 批量读取游戏名。
     *
     * @param gameIds 游戏 ID
     * @return 游戏 ID 到名称
     */
    Map<Long, String> findNamesByIds(List<Long> gameIds);
}
