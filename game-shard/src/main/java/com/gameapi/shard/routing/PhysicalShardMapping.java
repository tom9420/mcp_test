package com.gameapi.shard.routing;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** 首期映射：两台主库，每台 32 个逻辑库。 */
public final class PhysicalShardMapping {

    /** 主库 0 标识。 */
    public static final String PRIMARY_0 = "wallet-primary-0";

    /** 主库 1 标识。 */
    public static final String PRIMARY_1 = "wallet-primary-1";

    private static final int FIRST_PERIOD_PRIMARY0_SHARDS = 32;

    private PhysicalShardMapping() {
        // 禁止实例化。
    }

    /**
     * 按分片下标选择物理主库。
     *
     * @param shardIndex 分片下标
     * @return 主库标识
     */
    public static String primaryId(int shardIndex) {
        LogicalShard.databaseName(shardIndex);
        return shardIndex < FIRST_PERIOD_PRIMARY0_SHARDS ? PRIMARY_0 : PRIMARY_1;
    }

    /**
     * 按用户选择物理主库。
     *
     * @param userId 用户 ID
     * @return 主库标识
     */
    public static String primaryId(long userId) {
        return primaryId(LogicalShard.indexOf(userId));
    }

    /**
     * 返回首期逻辑库到主库的路由表。
     *
     * @return 路由表
     */
    public static Map<String, String> firstPeriodRoutes() {
        Map<String, String> routes = new LinkedHashMap<>();
        for (int i = 0; i < LogicalShard.shardCount(); i++) {
            routes.put(LogicalShard.databaseName(i), primaryId(i));
        }
        return Collections.unmodifiableMap(routes);
    }
}
