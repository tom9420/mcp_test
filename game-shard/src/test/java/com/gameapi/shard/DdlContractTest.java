package com.gameapi.shard;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DdlContractTest {

    @Test
    void walletDdlContainsVendorRefConstraint() throws Exception {
        assertTrue(walletDdl().contains("chk_vendor_ref"));
    }

    @Test
    void cancelAndRollbackRequireVendorRef() throws Exception {
        assertTrue(walletDdl().contains(
                "action IN ('CANCEL', 'ROLLBACK') AND ref_vendor_tx_id IS NOT NULL"));
    }

    @Test
    void betAndPayoutRequireNullVendorRef() throws Exception {
        assertTrue(walletDdl().contains(
                "action IN ('BET', 'PAYOUT') AND ref_vendor_tx_id IS NULL"));
    }

    @Test
    void walletDdlDoesNotCreateRiskDecisionLog() throws Exception {
        assertFalse(walletDdl().contains("risk_decision_log"));
    }

    @Test
    void walletOutboxUsesDailyPartitions() throws Exception {
        assertTrue(walletDdl().contains("PARTITION BY RANGE"));
    }

    @Test
    void clickHouseOwnsRiskDecisionLog() throws Exception {
        Path ddl = Path.of("..", "sql", "clickhouse", "V1__risk_decision_log.sql");
        assertTrue(Files.readString(ddl).contains("risk_decision_log"));
    }

    private static String walletDdl() throws Exception {
        return Files.readString(Path.of("..", "sql", "mysql", "V3__wallet_logical.sql"));
    }
}
