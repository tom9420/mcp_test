package com.gameapi.shard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LogicalShardTest {

    @Test
    void sameUserAlwaysMapsToSameLogicalDatabase() {
        long userId = 123456789L;
        String first = LogicalShard.databaseName(userId);
        String second = LogicalShard.databaseName(userId);
        assertEquals(first, second);
        assertTrue(first.matches("wallet_\\d{2}"));
    }

    @Test
    void firstPeriodSplitsThirtyTwoLogicalDatabasesPerPrimary() {
        assertEquals(PhysicalShardMapping.PRIMARY_0, PhysicalShardMapping.primaryId(0));
        assertEquals(PhysicalShardMapping.PRIMARY_0, PhysicalShardMapping.primaryId(31));
        assertEquals(PhysicalShardMapping.PRIMARY_1, PhysicalShardMapping.primaryId(32));
        assertEquals(PhysicalShardMapping.PRIMARY_1, PhysicalShardMapping.primaryId(63));
        assertEquals(64, PhysicalShardMapping.firstPeriodRoutes().size());
    }

    @Test
    void qualifiedTableUsesExplicitPrefix() {
        assertEquals("wallet_07.wallet_account", QualifiedTable.of("wallet_07", "wallet_account"));
        assertThrows(IllegalArgumentException.class, () -> QualifiedTable.of("wallet", "wallet_account"));
    }
}
