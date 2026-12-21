package com.gameapi.shard;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 独立用户库配置。 */
@Getter
@Setter
@ConfigurationProperties(prefix = UserDataSourceProperties.PREFIX)
public class UserDataSourceProperties {

    /** 配置前缀。 */
    public static final String PREFIX = "game.user-db";

    /** DEFAULT_POOL_SIZE。 */
    private static final int DEFAULT_POOL_SIZE = 16;

    /** DEFAULT_CONNECTION_TIMEOUT_MS。 */
    private static final long DEFAULT_CONNECTION_TIMEOUT_MS = 8000L;

    /** JDBC 地址。 */
    private String jdbcUrl;

    /** 用户名。 */
    private String username;

    /** 密码。 */
    private String password;

    /** 最大连接数。 */
    private int maximumPoolSize = DEFAULT_POOL_SIZE;

    /** 连接超时毫秒。 */
    private long connectionTimeoutMs = DEFAULT_CONNECTION_TIMEOUT_MS;
}
