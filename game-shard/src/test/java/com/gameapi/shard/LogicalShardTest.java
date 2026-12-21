package com.gameapi.shard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 逻辑分片与物理映射验收。 */
class LogicalShardTest {

    /** SAMPLE_USER_ID。 */
    private static final long SAMPLE_USER_ID = 123456789L;

    /** LAST_PRIMARY0_SHARD。 */
    private static final int LAST_PRIMARY0_SHARD = 31;

    /** FIRST_PRIMARY1_SHARD。 */
    private static final int FIRST_PRIMARY1_SHARD = 32;

    /** LAST_SHARD。 */
    private static final int LAST_SHARD = 63;

    /** FIRST_PERIOD_ROUTE_COUNT。 */
    private static final int FIRST_PERIOD_ROUTE_COUNT = 64;

    @Test
    void sameUserAlwaysMapsToSameLogicalDatabase() {
        assertEquals(LogicalShard.databaseName(SAMPLE_USER_ID), LogicalShard.databaseName(SAMPLE_USER_ID));
    }

    @Test
    void logicalDatabaseNameUsesWalletPrefix() {
        assertTrue(LogicalShard.databaseName(SAMPLE_USER_ID).matches("wallet_\\d{2}"));
    }

    @Test
    void shardZeroMapsToPrimary0() {
        assertEquals(PhysicalShardMapping.PRIMARY_0, PhysicalShardMapping.primaryId(0));
    }

    @Test
    void shardThirtyOneMapsToPrimary0() {
        assertEquals(PhysicalShardMapping.PRIMARY_0, PhysicalShardMapping.primaryId(LAST_PRIMARY0_SHARD));
    }

    @Test
    void shardThirtyTwoMapsToPrimary1() {
        assertEquals(PhysicalShardMapping.PRIMARY_1, PhysicalShardMapping.primaryId(FIRST_PRIMARY1_SHARD));
    }

    @Test
    void shardSixtyThreeMapsToPrimary1() {
        assertEquals(PhysicalShardMapping.PRIMARY_1, PhysicalShardMapping.primaryId(LAST_SHARD));
    }

    @Test
    void firstPeriodRouteTableHasSixtyFourEntries() {
        assertEquals(
                FIRST_PERIOD_ROUTE_COUNT,
                PhysicalShardMapping.firstPeriodRoutes().size());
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
