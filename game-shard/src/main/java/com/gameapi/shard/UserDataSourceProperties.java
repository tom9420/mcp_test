package com.gameapi.shard;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Independent user database. Registration and login are not implemented in SCAFFOLD_ONLY.
 */
@ConfigurationProperties(prefix = "game.user-db")
public class UserDataSourceProperties {

    private String jdbcUrl;
    private String username;
    private String password;
    private int maximumPoolSize = 16;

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

    public int getMaximumPoolSize() {
        return maximumPoolSize;
    }

    public void setMaximumPoolSize(int maximumPoolSize) {
        this.maximumPoolSize = maximumPoolSize;
    }
}
