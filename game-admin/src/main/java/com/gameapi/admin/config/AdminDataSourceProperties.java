package com.gameapi.admin.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 后台库配置，指向 config_db。 */
@Getter
@Setter
@ConfigurationProperties(prefix = AdminDataSourceProperties.PREFIX)
public class AdminDataSourceProperties {

    /** 配置前缀。 */
    public static final String PREFIX = "game.admin-db";

    private static final int DEFAULT_POOL_SIZE = 8;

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
