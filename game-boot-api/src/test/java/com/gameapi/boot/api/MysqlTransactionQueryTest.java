package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.shard.routing.LogicalShard;
import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

/** Testcontainers MySQL 下的资金历史与个人中心交易记录。 */
@SpringBootTest(
        properties = {
            "game.wallet.store=mysql",
            "game.user.id-worker-id=5",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token",
            "game.admin.jwt-secret=test-only-admin-jwt-secret-not-for-prod",
            "game.admin.bootstrap-username=admin",
            "game.admin.bootstrap-password=AdminPass1"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlTransactionQueryTest {

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String WALLET_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    private static final long TOKEN_TTL_SECONDS = 60L;

    private static final long GAME_ID = 77L;

    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
            .withUsername("game")
            .withPassword("test-mysql-secret");

    @Container
    private static final MySQLContainer ADMIN_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("config_db")
            .withUsername("game")
            .withPassword("test-mysql-secret");

    @Container
    private static final MySQLContainer WALLET0_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("wallet_root")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", WALLET_ISOLATION_CMD);

    @Container
    private static final MySQLContainer WALLET1_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("wallet_root")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", WALLET_ISOLATION_CMD);

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        initSchemas();
        registry.add("game.user-db.jdbc-url", USER_MYSQL::getJdbcUrl);
        registry.add("game.user-db.username", USER_MYSQL::getUsername);
        registry.add("game.user-db.password", USER_MYSQL::getPassword);
        registry.add("game.admin-db.jdbc-url", ADMIN_MYSQL::getJdbcUrl);
        registry.add("game.admin-db.username", ADMIN_MYSQL::getUsername);
        registry.add("game.admin-db.password", ADMIN_MYSQL::getPassword);
        registry.add("game.wallet.primary0.jdbc-url", () -> serverUrl(WALLET0_MYSQL));
        registry.add("game.wallet.primary0.username", WALLET0_MYSQL::getUsername);
        registry.add("game.wallet.primary0.password", WALLET0_MYSQL::getPassword);
        registry.add("game.wallet.primary1.jdbc-url", () -> serverUrl(WALLET1_MYSQL));
        registry.add("game.wallet.primary1.username", WALLET1_MYSQL::getUsername);
        registry.add("game.wallet.primary1.password", WALLET1_MYSQL::getPassword);
    }

    @Test
    void walletHistoryReadsShardLedgerAndHidesInternalFields() throws Exception {
        long userId = openUser("mysql-tx-1");
        credit(userId, "SC", "6.00", "src-mysql-tx", "idem-mysql-tx");
        String token = issueToken(userId);
        MvcResult result = mockMvc.perform(authed(get("/api/wallet/transactions"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].bizId").value("src-mysql-tx"))
                .andExpect(jsonPath("$.data.list[0].balanceAfter").value("6.00"))
                .andReturn();
        String body = result.getResponse().getContentAsString();
        assertFalse(body.contains("idempotencyKey"));
        assertFalse(body.contains("frozenAfter"));
        assertFalse(body.contains("lockedScBalance"));
        String db = LogicalShard.databaseName(userId);
        String ledgerCount = "SELECT COUNT(*) FROM " + db + ".wallet_ledger WHERE user_id = ?";
        assertEquals(1, count(containerOf(userId), ledgerCount, userId));
    }

    @Test
    void gameRoundUsesVendorTablesOnSameShard() throws Exception {
        long userId = openUser("mysql-tx-game");
        credit(userId, "SC", "10.00", "src-mysql-game", "idem-mysql-game");
        long betLedger = debit(userId, "SC", "2.00", "src-mysql-bet", "idem-mysql-bet");
        long winLedger = credit(userId, "5.00", "src-mysql-win", "idem-mysql-win");
        insertCatalog();
        insertRound(userId, betLedger, winLedger);
        String token = issueToken(userId);
        mockMvc.perform(authed(get("/api/user/transactions").param("type", "GAME"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].roundId").value("mysql-round"))
                .andExpect(jsonPath("$.data.list[0].gameName").value("Lucky Seven"))
                .andExpect(jsonPath("$.data.list[0].betAmount").value("2.00"))
                .andExpect(jsonPath("$.data.list[0].winAmount").value("5.00"))
                .andExpect(jsonPath("$.data.list[0].balanceBefore").value("10.00"))
                .andExpect(jsonPath("$.data.list[0].balanceAfter").value("13.00"));
        mockMvc.perform(authed(
                        get("/api/user/transactions").param("type", "GAME").param("gameName", "Lucky Seven"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
    }

    @Test
    void ledgerAndVendorExplainUseUserCreatedIndex() throws Exception {
        long userId = openUser("mysql-tx-explain");
        credit(userId, "GC", "1", "src-mysql-ex", "idem-mysql-ex");
        String db = LogicalShard.databaseName(userId);
        MySQLContainer container = containerOf(userId);
        assertNotEquals("ALL", explainType(container, ledgerExplain(db, userId)));
        assertEquals("idx_user_created", explainKey(container, ledgerExplain(db, userId)));
        assertNotEquals("ALL", explainType(container, vendorExplain(db, userId)));
        assertEquals("idx_user_created", explainKey(container, vendorExplain(db, userId)));
        assertNotEquals("ALL", explainType(container, settleExplain(db, userId)));
        assertEquals("idx_user_created", explainKey(container, settleExplain(db, userId)));
        assertEquals("READ-COMMITTED", isolation(container));
    }

    private static String ledgerExplain(String db, long userId) {
        return "EXPLAIN SELECT ledger_id, currency, biz_type, biz_id, direction, amount,"
                + " available_after, created_at FROM "
                + db
                + ".wallet_ledger WHERE user_id = "
                + userId
                + " AND created_at >= '2026-01-01 00:00:00.000' AND created_at < '2026-12-31 00:00:00.000'"
                + " ORDER BY created_at DESC, ledger_id DESC LIMIT 20 OFFSET 0";
    }

    private static String vendorExplain(String db, long userId) {
        return "EXPLAIN SELECT tx_order_id, user_id, game_id, vendor_round_id, action, currency, amount, status,"
                + " wallet_ledger_id, created_at FROM "
                + db
                + ".vendor_tx_order WHERE user_id = "
                + userId
                + " AND created_at >= '2026-01-01 00:00:00.000' AND created_at < '2026-12-31 00:00:00.000'"
                + " ORDER BY created_at DESC, tx_order_id DESC LIMIT 500";
    }

    private static String settleExplain(String db, long userId) {
        return "EXPLAIN SELECT settle_id, tx_order_id, user_id, vendor_round_id, settle_type, amount, status,"
                + " wallet_ledger_id, created_at FROM "
                + db
                + ".game_settle_order WHERE user_id = "
                + userId
                + " AND created_at >= '2026-01-01 00:00:00.000' AND created_at < '2026-12-31 00:00:00.000'"
                + " ORDER BY created_at DESC, settle_id DESC LIMIT 500";
    }

    private void insertCatalog() throws SQLException {
        String sql = "INSERT INTO game_catalog (game_id, vendor_code, game_code, game_name, status, config_version,"
                + " updated_at) VALUES (?, 'demo', 'lucky-seven', 'Lucky Seven', 1, 1, UTC_TIMESTAMP(3))"
                + " ON DUPLICATE KEY UPDATE game_name = game_name";
        try (Connection connection = DriverManager.getConnection(
                        ADMIN_MYSQL.getJdbcUrl(), ADMIN_MYSQL.getUsername(), ADMIN_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, GAME_ID);
            statement.executeUpdate();
        }
    }

    private void insertRound(long userId, long betLedger, long winLedger) throws SQLException {
        String db = LogicalShard.databaseName(userId);
        MySQLContainer container = containerOf(userId);
        insertVendor(container, db, betVendor(userId, betLedger));
        insertVendor(container, db, winVendor(userId, winLedger));
        insertSettle(container, db, betSettle(userId, betLedger));
        insertSettle(container, db, winSettle(userId, winLedger));
    }

    private static VendorFixture betVendor(long userId, long ledgerId) {
        VendorFixture row = new VendorFixture();
        row.txOrderId = 8001L;
        row.userId = userId;
        row.vendorTxId = "mysql-bet";
        row.action = "BET";
        row.amount = 200L;
        row.ledgerId = ledgerId;
        return row;
    }

    private static VendorFixture winVendor(long userId, long ledgerId) {
        VendorFixture row = new VendorFixture();
        row.txOrderId = 8002L;
        row.userId = userId;
        row.vendorTxId = "mysql-win";
        row.action = "PAYOUT";
        row.amount = 500L;
        row.ledgerId = ledgerId;
        return row;
    }

    private static SettleFixture betSettle(long userId, long ledgerId) {
        SettleFixture row = new SettleFixture();
        row.settleId = 9001L;
        row.txOrderId = 8001L;
        row.userId = userId;
        row.settleType = "BET";
        row.amount = 200L;
        row.ledgerId = ledgerId;
        return row;
    }

    private static SettleFixture winSettle(long userId, long ledgerId) {
        SettleFixture row = new SettleFixture();
        row.settleId = 9002L;
        row.txOrderId = 8002L;
        row.userId = userId;
        row.settleType = "PAYOUT";
        row.amount = 500L;
        row.ledgerId = ledgerId;
        return row;
    }

    private static void insertVendor(MySQLContainer container, String db, VendorFixture row) throws SQLException {
        String sql = "INSERT INTO "
                + db
                + ".vendor_tx_order (tx_order_id, vendor_code, vendor_tx_id, vendor_round_id, user_id, game_id,"
                + " action, currency, amount, status, wallet_ledger_id, ref_vendor_tx_id, created_at, updated_at)"
                + " VALUES (?, 'demo', ?, 'mysql-round', ?, ?, ?, 'SC', ?, 2, ?, NULL, UTC_TIMESTAMP(3),"
                + " UTC_TIMESTAMP(3))";
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, row.txOrderId);
            statement.setString(2, row.vendorTxId);
            statement.setLong(3, row.userId);
            statement.setLong(4, GAME_ID);
            statement.setString(5, row.action);
            statement.setLong(6, row.amount);
            statement.setLong(7, row.ledgerId);
            statement.executeUpdate();
        }
    }

    private static void insertSettle(MySQLContainer container, String db, SettleFixture row) throws SQLException {
        String sql = "INSERT INTO "
                + db
                + ".game_settle_order (settle_id, tx_order_id, user_id, vendor_round_id, settle_type, amount,"
                + " status, wallet_ledger_id, created_at, updated_at) VALUES (?, ?, ?, 'mysql-round', ?, ?, 2, ?,"
                + " UTC_TIMESTAMP(3), UTC_TIMESTAMP(3))";
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, row.settleId);
            statement.setLong(2, row.txOrderId);
            statement.setLong(3, row.userId);
            statement.setString(4, row.settleType);
            statement.setLong(5, row.amount);
            statement.setLong(6, row.ledgerId);
            statement.executeUpdate();
        }
    }

    /** 厂商注单夹具。 */
    private static final class VendorFixture {
        private long txOrderId;
        private long userId;
        private String vendorTxId;
        private String action;
        private long amount;
        private long ledgerId;
    }

    /** 结算单夹具。 */
    private static final class SettleFixture {
        private long settleId;
        private long txOrderId;
        private long userId;
        private String settleType;
        private long amount;
        private long ledgerId;
    }

    private void credit(long userId, String currency, String amount, String sourceId, String idem) throws Exception {
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, currency, amount, sourceId, idem)))
                .andExpect(status().isOk());
    }

    private long debit(long userId, String currency, String amount, String sourceId, String idem) throws Exception {
        MvcResult result = mockMvc.perform(internal(post("/api/internal/wallet/debit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, currency, amount, sourceId, idem)))
                .andExpect(status().isOk())
                .andReturn();
        Number ledgerId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.ledger_id");
        return ledgerId.longValue();
    }

    private long credit(long userId, String amount, String sourceId, String idem) throws Exception {
        MvcResult result = mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", amount, sourceId, idem)))
                .andExpect(status().isOk())
                .andReturn();
        Number ledgerId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.ledger_id");
        return ledgerId.longValue();
    }

    private long openUser(String loginName) throws Exception {
        MvcResult created = mockMvc.perform(internal(post("/internal/users"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        mockMvc.perform(internal(post("/internal/wallet/open"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId.longValue() + "}"))
                .andExpect(status().isOk());
        return userId.longValue();
    }

    private String issueToken(long userId) throws Exception {
        MvcResult issued = mockMvc.perform(internal(post("/internal/auth/token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + ",\"ttlSeconds\":" + TOKEN_TTL_SECONDS + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(issued.getResponse().getContentAsString(), "$.data.token");
    }

    private static String creditBody(long userId, String currency, String amount, String sourceId, String idem) {
        return "{\"user_id\":" + userId + ",\"currency\":\"" + currency + "\",\"amount\":" + amount
                + ",\"source_id\":\"" + sourceId + "\",\"idempotency_key\":\"" + idem + "\"}";
    }

    private static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder builder, String token) {
        return builder.header(ClientHeaders.PLATFORM, "android")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, "device-mysql-tx")
                .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }

    private static void initSchemas() throws Exception {
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V1__user.sql"));
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V2__config.sql"));
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V6__admin.sql"));
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V7__auth_config.sql"));
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V12__admin_user_permissions.sql"));
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V13__wallet_admin.sql"));
        initWalletShards(WALLET0_MYSQL, 0, 32);
        initWalletShards(WALLET1_MYSQL, 32, 64);
    }

    private static void initWalletShards(MySQLContainer container, int from, int to) throws Exception {
        for (int shard = from; shard < to; shard++) {
            String database = LogicalShard.databaseName(shard);
            executeAsRoot(container, "CREATE DATABASE IF NOT EXISTS " + database);
            executeAsRoot(container, "GRANT ALL ON " + database + ".* TO 'game'@'%'");
            applySql(container, database, Path.of("..", "sql", "mysql", "V3__wallet_logical.sql"));
            applySql(container, database, Path.of("..", "sql", "mysql", "V4__wallet_preference.sql"));
        }
    }

    private static MySQLContainer containerOf(long userId) {
        return LogicalShard.indexOf(userId) < 32 ? WALLET0_MYSQL : WALLET1_MYSQL;
    }

    private static String serverUrl(MySQLContainer container) {
        String url = "jdbc:mysql://"
                + container.getHost()
                + ":"
                + container.getMappedPort(MySQLContainer.MYSQL_PORT)
                + "/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
        if (container == USER_MYSQL || container == ADMIN_MYSQL) {
            return url;
        }
        return url + "&sessionVariables=transaction_isolation='READ-COMMITTED'";
    }

    private static void applySql(MySQLContainer container, String database, Path sqlFile) throws Exception {
        String sql = Files.readString(sqlFile);
        try (Connection connection =
                        DriverManager.getConnection(serverUrl(container), MYSQL_ROOT, container.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("USE `" + database + "`");
            for (String part : sql.split(";")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    statement.execute(trimmed);
                }
            }
        }
    }

    private static void executeAsRoot(MySQLContainer container, String sql) throws SQLException {
        try (Connection connection =
                        DriverManager.getConnection(serverUrl(container), MYSQL_ROOT, container.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static int count(MySQLContainer container, String sql, long userId) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private static String explainType(MySQLContainer container, String sql) throws SQLException {
        return explainColumn(container, sql, "type");
    }

    private static String explainKey(MySQLContainer container, String sql) throws SQLException {
        return explainColumn(container, sql, "key");
    }

    private static String explainColumn(MySQLContainer container, String sql, String column) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getString(column);
        }
    }

    private static String isolation(MySQLContainer container) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("SELECT @@transaction_isolation")) {
            resultSet.next();
            return resultSet.getString(1);
        }
    }
}
