package com.gameapi.shard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gameapi.shard.config.UserDataSourceProperties;
import com.gameapi.shard.config.WalletDataSourceProperties;
import org.junit.jupiter.api.Test;

/** 钱包连接池默认值验收。 */
class WalletPoolDefaultsTest {

    private static final int MIN_POOL = 32;

    private static final int MAX_POOL = 64;

    private static final int EXPECTED_POOL = 48;

    private static final long EXPECTED_TIMEOUT_MS = 8000L;

    @Test
    void firstPeriodPoolSizeDefaultsToFortyEight() {
        assertEquals(EXPECTED_POOL, new WalletDataSourceProperties().getMaximumPoolSize());
    }

    @Test
    void firstPeriodPoolSizeFallsInConfiguredBand() {
        int size = new WalletDataSourceProperties().getMaximumPoolSize();
        assertTrue(size >= MIN_POOL && size <= MAX_POOL);
    }

    @Test
    void walletConnectionTimeoutDefaultsToEightSeconds() {
        assertEquals(EXPECTED_TIMEOUT_MS, new WalletDataSourceProperties().getConnectionTimeoutMs());
    }

    @Test
    void userDbConnectionTimeoutDefaultsToEightSeconds() {
        assertEquals(EXPECTED_TIMEOUT_MS, new UserDataSourceProperties().getConnectionTimeoutMs());
    }
}
