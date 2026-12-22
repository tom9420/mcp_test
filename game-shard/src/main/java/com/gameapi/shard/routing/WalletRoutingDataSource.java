package com.gameapi.shard.routing;

import com.gameapi.shard.context.WalletShardContext;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

/** 按 {@link WalletShardContext} 选择的物理主库路由钱包连接。 */
public class WalletRoutingDataSource extends AbstractRoutingDataSource {

    /**
     * 返回当前查找键。
     *
     * @return 物理主库标识
     */
    @Override
    protected Object determineCurrentLookupKey() {
        Long userId = WalletShardContext.userId();
        if (userId == null) {
            throw new IllegalStateException(WalletShardContext.USER_ID_REQUIRED);
        }
        return PhysicalShardMapping.primaryId(userId);
    }
}
