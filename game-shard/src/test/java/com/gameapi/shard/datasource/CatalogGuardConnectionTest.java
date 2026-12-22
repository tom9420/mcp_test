package com.gameapi.shard.datasource;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLFeatureNotSupportedException;
import org.junit.jupiter.api.Test;

/** 目录切换拦截验收。 */
class CatalogGuardConnectionTest {

    @Test
    void rejectsUseStatement() {
        assertThrows(SQLFeatureNotSupportedException.class, () -> CatalogGuardConnection.rejectUse("USE wallet_01"));
    }
}
