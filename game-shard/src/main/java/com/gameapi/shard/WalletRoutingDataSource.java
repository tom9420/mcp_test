package com.gameapi.shard;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

/**
 * Routes wallet connections to the physical primary selected by {@link WalletShardContext}.
 */
public class WalletRoutingDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        Long userId = WalletShardContext.userId();
        if (userId == null) {
            throw new IllegalStateException("wallet shard userId is required");
        }
        return PhysicalShardMapping.primaryId(userId);
    }
}
