package com.gameapi.wallet.config;

import com.gameapi.shard.config.WalletDataSourceProperties;
import com.gameapi.wallet.freeze.mapper.WalletFreezeQueryMapper;
import com.gameapi.wallet.service.PlusWalletFreezeQueryStore;
import com.gameapi.wallet.service.WalletFreezeQueryService;
import com.gameapi.wallet.service.WalletFreezeQueryStore;
import com.gameapi.wallet.service.WalletStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 装配后台内部冻结只读查询。 */
@Configuration
public class WalletFreezeConfiguration {

    /**
     * 在钱包主库存在时创建冻结明细存储。
     *
     * @param freezeQueryMapper 冻结查询 Mapper
     * @return 冻结查询存储
     */
    @Bean
    @ConditionalOnProperty(prefix = WalletDataSourceProperties.PRIMARY0_PREFIX, name = "jdbc-url")
    public WalletFreezeQueryStore walletFreezeQueryStore(WalletFreezeQueryMapper freezeQueryMapper) {
        return new PlusWalletFreezeQueryStore(freezeQueryMapper);
    }

    /**
     * 提供内部冻结只读查询。
     *
     * @param walletStore 钱包存储
     * @param freezeQueryStore 冻结明细存储
     * @return 冻结查询服务
     */
    @Bean
    @ConditionalOnBean({WalletStore.class, WalletFreezeQueryStore.class})
    public WalletFreezeQueryService walletFreezeQueryService(
            WalletStore walletStore, WalletFreezeQueryStore freezeQueryStore) {
        return new WalletFreezeQueryService(walletStore, freezeQueryStore);
    }
}
