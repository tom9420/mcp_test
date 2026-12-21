package com.gameapi.shard;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Wallet physical datasources. Pool size is configurable.
 * First period default is 48 (allowed band 32-64). After scaling to 16 primaries, tune back to 8-10.
 */
@ConfigurationProperties(prefix = "game.wallet")
public class WalletDataSourceProperties {

    /**
     * Hikari maximumPoolSize. First period default 48 (band 32-64).
     * When the cluster reaches 16 physical primaries, set this back to 8-10.
     */
    private int maximumPoolSize = 48;

    private long connectionTimeoutMs = 8L;

    private Physical primary0 = new Physical();

    private Physical primary1 = new Physical();

    public int getMaximumPoolSize() {
        return maximumPoolSize;
    }

    public void setMaximumPoolSize(int maximumPoolSize) {
        this.maximumPoolSize = maximumPoolSize;
    }

    public long getConnectionTimeoutMs() {
        return connectionTimeoutMs;
    }

    public void setConnectionTimeoutMs(long connectionTimeoutMs) {
        this.connectionTimeoutMs = connectionTimeoutMs;
    }

    public Physical getPrimary0() {
        return primary0;
    }

    public void setPrimary0(Physical primary0) {
        this.primary0 = primary0;
    }

    public Physical getPrimary1() {
        return primary1;
    }

    public void setPrimary1(Physical primary1) {
        this.primary1 = primary1;
    }

    public static class Physical {
        private String jdbcUrl;
        private String username;
        private String password;

        public String getJdbcUrl() {
            return jdbcUrl;
        }

        public void setJdbcUrl(String jdbcUrl) {
            this.jdbcUrl = jdbcUrl;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
