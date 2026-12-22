package com.gameapi.shard.routing;

/** 固定 64 路逻辑分片。上线后哈希必须保持稳定。 */
public final class LogicalShard {

    /** 逻辑分片数量。 */
    public static final int COUNT = 64;

    private LogicalShard() {
        // 禁止实例化。
    }

    /**
     * 返回逻辑分片数量。
     *
     * @return 分片数量
     */
    public static int shardCount() {
        return COUNT;
    }

    /**
     * 计算用户所属逻辑分片下标。
     *
     * @param userId 用户 ID
     * @return 分片下标
     */
    public static int indexOf(long userId) {
        return Long.hashCode(userId) & (COUNT - 1);
    }

    /**
     * 按用户计算逻辑库名。
     *
     * @param userId 用户 ID
     * @return 逻辑库名
     */
    public static String databaseName(long userId) {
        return databaseName(indexOf(userId));
    }

    /**
     * 按分片下标计算逻辑库名。
     *
     * @param shardIndex 分片下标
     * @return 逻辑库名
     */
    public static String databaseName(int shardIndex) {
        if (shardIndex < 0 || shardIndex >= COUNT) {
            throw new IllegalArgumentException("shardIndex out of range: " + shardIndex);
        }
        return String.format("wallet_%02d", shardIndex);
    }
}
