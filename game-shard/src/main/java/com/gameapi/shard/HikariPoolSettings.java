package com.gameapi.shard;

import lombok.Builder;
import lombok.Getter;

/** Hikari 连接池参数，避免配置方法参数超过上限。 */
@Getter
@Builder
public class HikariPoolSettings {

    /** 连接池名称。 */
    private final String poolName;

    /** JDBC 地址。 */
    private final String jdbcUrl;

    /** 用户名。 */
    private final String username;

    /** 密码。 */
    private final String password;

    /** 最大连接数。 */
    private final int maximumPoolSize;

    /** 连接超时毫秒。 */
    private final long connectionTimeoutMs;
}
