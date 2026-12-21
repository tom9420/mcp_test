package com.gameapi.shard;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DdlContractTest {

    @Test
    void walletDdlMatchesApprovedDetails() throws Exception {
        Path ddl = Path.of("..", "sql", "mysql", "V3__wallet_logical.sql");
        String sql = Files.readString(ddl);
        assertTrue(sql.contains("chk_vendor_ref"));
        assertTrue(sql.contains("action IN ('CANCEL', 'ROLLBACK') AND ref_vendor_tx_id IS NOT NULL"));
        assertTrue(sql.contains("action IN ('BET', 'PAYOUT') AND ref_vendor_tx_id IS NULL"));
        assertFalse(sql.contains("risk_decision_log"));
        assertTrue(sql.contains("PARTITION BY RANGE"));
    }

    @Test
    void clickHouseOwnsRiskDecisionLog() throws Exception {
        Path ddl = Path.of("..", "sql", "clickhouse", "V1__risk_decision_log.sql");
        String sql = Files.readString(ddl);
        assertTrue(sql.contains("risk_decision_log"));
    }
}
