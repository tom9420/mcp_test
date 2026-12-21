package com.gameapi.shard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LogicalShardTest {

    @Test
    void sameUserAlwaysMapsToSameLogicalDatabase() {
        long userId = 123456789L;
        assertEquals(LogicalShard.databaseName(userId), LogicalShard.databaseName(userId));
    }

    @Test
    void logicalDatabaseNameUsesWalletPrefix() {
        assertTrue(LogicalShard.databaseName(123456789L).matches("wallet_\\d{2}"));
    }

    @Test
    void shardZeroMapsToPrimary0() {
        assertEquals(PhysicalShardMapping.PRIMARY_0, PhysicalShardMapping.primaryId(0));
    }

    @Test
    void shardThirtyOneMapsToPrimary0() {
        assertEquals(PhysicalShardMapping.PRIMARY_0, PhysicalShardMapping.primaryId(31));
    }

    @Test
    void shardThirtyTwoMapsToPrimary1() {
        assertEquals(PhysicalShardMapping.PRIMARY_1, PhysicalShardMapping.primaryId(32));
    }

    @Test
    void shardSixtyThreeMapsToPrimary1() {
        assertEquals(PhysicalShardMapping.PRIMARY_1, PhysicalShardMapping.primaryId(63));
    }

    @Test
    void firstPeriodRouteTableHasSixtyFourEntries() {
        assertEquals(64, PhysicalShardMapping.firstPeriodRoutes().size());
    }

    @Test
    void qualifiedTableUsesExplicitPrefix() {
        assertEquals("wallet_07.wallet_account", QualifiedTable.of("wallet_07", "wallet_account"));
    }

    @Test
    void qualifiedTableRejectsUnprefixedDatabase() {
        assertThrows(IllegalArgumentException.class, () -> QualifiedTable.of("wallet", "wallet_account"));
    }
}
