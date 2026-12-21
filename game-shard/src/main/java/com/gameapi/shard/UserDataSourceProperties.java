package com.gameapi.shard;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Independent user database. Registration and login are not implemented in SCAFFOLD_ONLY.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = UserDataSourceProperties.PREFIX)
public class UserDataSourceProperties {

    public static final String PREFIX = "game.user-db";

    private static final int DEFAULT_POOL_SIZE = 16;
    private static final long DEFAULT_CONNECTION_TIMEOUT_MS = 8000L;

    private String jdbcUrl;
    private String username;
    private String password;
    private int maximumPoolSize = DEFAULT_POOL_SIZE;
    private long connectionTimeoutMs = DEFAULT_CONNECTION_TIMEOUT_MS;
}
