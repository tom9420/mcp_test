package com.gameapi.boot.api.service;

import com.gameapi.admin.mapper.GameCatalogMapper;
import com.gameapi.admin.model.dto.GameCatalogNameDTO;
import com.gameapi.wallet.service.GameCatalogLookup;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

/** 从配置库批量读取游戏名。 */
@RequiredArgsConstructor
public class AdminGameCatalogLookup implements GameCatalogLookup {

    private final GameCatalogMapper gameCatalogMapper;

    /**
     * 按游戏名精确查找游戏 ID。
     *
     * @param gameName 游戏名
     * @param limit 返回上限
     * @return 游戏 ID
     */
    @Override
    public List<Long> findIdsByName(String gameName, int limit) {
        return gameCatalogMapper.findIdsByName(gameName, limit);
    }

    /**
     * 批量读取游戏名。
     *
     * @param gameIds 游戏 ID
     * @return 游戏 ID 到名称
     */
    @Override
    public Map<Long, String> findNamesByIds(List<Long> gameIds) {
        if (gameIds == null || gameIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (GameCatalogNameDTO row : gameCatalogMapper.findNamesByIds(gameIds)) {
            names.put(row.getGameId(), row.getGameName());
        }
        return names;
    }
}
