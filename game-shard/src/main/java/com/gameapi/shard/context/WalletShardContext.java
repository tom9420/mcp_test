package com.gameapi.shard.context;

import com.gameapi.shard.routing.LogicalShard;

/** 保存当前钱包 {@code user_id}，使路由与动态表名保持一致。 */
public final class WalletShardContext {

    /** 缺少 userId 时的错误说明。 */
    public static final String USER_ID_REQUIRED = "wallet shard userId is required";

    /** 当前线程用户 ID。 */
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

    private WalletShardContext() {
        // 禁止实例化。
    }

    /**
     * 设置当前用户 ID。
     *
     * @param userId 用户 ID
     */
    public static void setUserId(long userId) {
        USER_ID.set(userId);
    }

    /**
     * 返回当前用户 ID。
     *
     * @return 用户 ID，未设置时为 null
     */
    public static Long userId() {
        return USER_ID.get();
    }

    /**
     * 返回当前逻辑库名。
     *
     * @return 逻辑库名
     */
    public static String logicalDb() {
        Long userId = USER_ID.get();
        if (userId == null) {
            throw new IllegalStateException(USER_ID_REQUIRED);
        }
        return LogicalShard.databaseName(userId);
    }

    /** 清理当前线程上的分片上下文。 */
    public static void clear() {
        USER_ID.remove();
    }
}
