package com.gameapi.shard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WalletPoolDefaultsTest {

    @Test
    void firstPeriodPoolSizeFallsInConfiguredBand() {
        WalletDataSourceProperties properties = new WalletDataSourceProperties();
        int size = properties.getMaximumPoolSize();
        assertEquals(48, size);
        assertTrue(size >= 32 && size <= 64);
    }
}
