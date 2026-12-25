package com.gameapi.admin.model.dto;

import lombok.Getter;
import lombok.Setter;

/** 游戏目录名称。 */
@Getter
@Setter
public class GameCatalogNameDTO {

    /** 游戏 ID。 */
    private Long gameId;

    /** 游戏名。 */
    private String gameName;
}
