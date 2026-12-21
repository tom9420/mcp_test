package com.gameapi.shard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WalletPoolDefaultsTest {

    @Test
    void firstPeriodPoolSizeDefaultsToFortyEight() {
        assertEquals(48, new WalletDataSourceProperties().getMaximumPoolSize());
    }

    @Test
    void firstPeriodPoolSizeFallsInConfiguredBand() {
        int size = new WalletDataSourceProperties().getMaximumPoolSize();
        assertTrue(size >= 32 && size <= 64);
    }
}
