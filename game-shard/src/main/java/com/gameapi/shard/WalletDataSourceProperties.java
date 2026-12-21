package com.gameapi.shard;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Wallet physical datasources. Pool size is configurable.
 * First period default is 48 (allowed band 32-64). After scaling to 16 primaries, tune back to 8-10.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "game.wallet")
public class WalletDataSourceProperties {

    private static final int DEFAULT_POOL_SIZE = 48;
    private static final long DEFAULT_CONNECTION_TIMEOUT_MS = 8000L;

    /**
     * Hikari maximumPoolSize. First period default 48 (band 32-64).
     * When the cluster reaches 16 physical primaries, set this back to 8-10.
     */
    private int maximumPoolSize = DEFAULT_POOL_SIZE;

    private long connectionTimeoutMs = DEFAULT_CONNECTION_TIMEOUT_MS;

    private Physical primary0 = new Physical();

    private Physical primary1 = new Physical();

    @Getter
    @Setter
    public static class Physical {
        private String jdbcUrl;
        private String username;
        private String password;
    }
}
