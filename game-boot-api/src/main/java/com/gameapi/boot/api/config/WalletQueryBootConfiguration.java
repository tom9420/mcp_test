package com.gameapi.boot.api.config;

import com.gameapi.admin.config.AdminDataSourceProperties;
import com.gameapi.admin.mapper.GameCatalogMapper;
import com.gameapi.boot.api.service.AdminGameCatalogLookup;
import com.gameapi.wallet.service.GameCatalogLookup;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/** 配置库可用时用真实游戏目录覆盖空实现。 */
@Configuration
public class WalletQueryBootConfiguration {

    /**
     * 提供配置库游戏目录查询。
     *
     * @param gameCatalogMapper 目录 Mapper
     * @return 目录查询
     */
    @Bean
    @Primary
    @ConditionalOnProperty(prefix = AdminDataSourceProperties.PREFIX, name = "jdbc-url")
    public GameCatalogLookup adminGameCatalogLookup(GameCatalogMapper gameCatalogMapper) {
        return new AdminGameCatalogLookup(gameCatalogMapper);
    }
}
