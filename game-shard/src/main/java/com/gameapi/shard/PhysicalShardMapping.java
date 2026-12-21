package com.gameapi.shard;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * First-period mapping: two primaries, 32 logical databases each.
 */
public final class PhysicalShardMapping {

    public static final String PRIMARY_0 = "wallet-primary-0";
    public static final String PRIMARY_1 = "wallet-primary-1";
    private static final int FIRST_PERIOD_PRIMARY0_SHARDS = 32;

    private PhysicalShardMapping() {
    }

    public static String primaryId(int shardIndex) {
        LogicalShard.databaseName(shardIndex);
        return shardIndex < FIRST_PERIOD_PRIMARY0_SHARDS ? PRIMARY_0 : PRIMARY_1;
    }

    public static String primaryId(long userId) {
        return primaryId(LogicalShard.indexOf(userId));
    }

    public static Map<String, String> firstPeriodRoutes() {
        Map<String, String> routes = new LinkedHashMap<>();
        for (int i = 0; i < LogicalShard.COUNT; i++) {
            routes.put(LogicalShard.databaseName(i), primaryId(i));
        }
        return routes;
    }
}
