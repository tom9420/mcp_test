package com.gameapi.shard.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 钱包物理数据源配置。连接池大小可配置。 首期默认 48（允许区间 32-64）。扩到 16 台主库后调回 8-10。 */
@Getter
@Setter
@ConfigurationProperties(prefix = WalletDataSourceProperties.PREFIX)
public class WalletDataSourceProperties {

    /** 钱包配置前缀。 */
    public static final String PREFIX = "game.wallet";

    /** 主库 0 配置前缀。 */
    public static final String PRIMARY0_PREFIX = "game.wallet.primary0";

    private static final int DEFAULT_POOL_SIZE = 48;

    private static final long DEFAULT_CONNECTION_TIMEOUT_MS = 8000L;

    /** Hikari maximumPoolSize。首期默认 48（区间 32-64）。 集群达到 16 台物理主库后，调回 8-10。 */
    private int maximumPoolSize = DEFAULT_POOL_SIZE;

    /** 连接超时毫秒。 */
    private long connectionTimeoutMs = DEFAULT_CONNECTION_TIMEOUT_MS;

    /** 主库 0。 */
    private Physical primary0 = new Physical();

    /** 主库 1。 */
    private Physical primary1 = new Physical();

    /** 单台物理主库连接信息。 */
    @Getter
    @Setter
    public static class Physical {
        /** JDBC 地址。 */
        private String jdbcUrl;

        /** 用户名。 */
        private String username;

        /** 密码。 */
        private String password;
    }
}
