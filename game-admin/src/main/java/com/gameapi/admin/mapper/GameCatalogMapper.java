package com.gameapi.admin.mapper;

import com.gameapi.admin.model.dto.GameCatalogNameDTO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 游戏目录只读访问。 */
@Mapper
public interface GameCatalogMapper {

    /**
     * 按游戏名精确查找游戏 ID。
     *
     * @param gameName 游戏名
     * @param limit 返回上限
     * @return 游戏 ID
     */
    @Select("SELECT game_id FROM game_catalog WHERE game_name = #{gameName} LIMIT #{limit}")
    List<Long> findIdsByName(@Param("gameName") String gameName, @Param("limit") int limit);

    /**
     * 按游戏 ID 批量读取名称。
     *
     * @param gameIds 游戏 ID
     * @return 名称投影
     */
    @Select({
        "<script>",
        "SELECT game_id AS gameId, game_name AS gameName FROM game_catalog WHERE game_id IN",
        "<foreach collection='gameIds' item='gameId' open='(' separator=',' close=')'>",
        "#{gameId}",
        "</foreach>",
        "</script>"
    })
    List<GameCatalogNameDTO> findNamesByIds(@Param("gameIds") List<Long> gameIds);
}
