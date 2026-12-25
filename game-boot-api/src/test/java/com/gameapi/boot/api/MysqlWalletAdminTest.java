package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.admin.service.WalletExceptionStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.shard.routing.LogicalShard;
import com.gameapi.wallet.service.WalletStore;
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
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

/** Testcontainers MySQL 下的后台钱包配置、调账与异常队列。 */
@SpringBootTest(
        properties = {
            "game.wallet.store=mysql",
            "game.user.id-worker-id=8",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token",
            "game.admin.jwt-secret=test-only-admin-jwt-secret-not-for-prod",
            "game.admin.bootstrap-username=admin",
            "game.admin.bootstrap-password=AdminPass1"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlWalletAdminTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String WALLET_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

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

    @Autowired
    private WalletStore walletStore;

    @Autowired
    private WalletExceptionStore exceptionStore;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        initSchemas();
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
    void adjustWritesIdempotentAndLedgerAndRetryKeepsBalance() throws Exception {
        String token = login();
        long userId = 704L;
        walletStore.openIfAbsent(userId);
        mockMvc.perform(adjust(token, "mysql-c1", adjustBody(userId, "SC", "CREDIT", "6.00", "mysql-credit")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"));
        mockMvc.perform(adjust(token, "mysql-c1", adjustBody(userId, "SC", "CREDIT", "6.00", "mysql-credit")))
                .andExpect(status().isOk());
        mockMvc.perform(adjust(token, "mysql-c1", adjustBody(userId, "SC", "CREDIT", "7.00", "mysql-credit")))
                .andExpect(status().isConflict());
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        assertEquals(600L, available(container, db, userId, "SC"));
        assertEquals(1, count(container, "SELECT COUNT(*) FROM " + db + ".wallet_ledger WHERE user_id = ?", userId));
        assertEquals(
                1,
                count(
                        container,
                        "SELECT COUNT(*) FROM " + db
                                + ".wallet_idempotent WHERE user_id = ? AND biz_type = 'MANUAL_ADJUST'",
                        userId));
        assertEquals("mysql-credit", reasonOf(container, db, userId));
        assertEquals(1, countAdmin("SELECT COUNT(*) FROM wallet_adjust WHERE user_id = ?", userId));
    }

    @Test
    void adminHoldReleaseDoesNotTouchRedeemLockedSc() throws Exception {
        String token = login();
        long userId = 768L;
        walletStore.openIfAbsent(userId);
        mockMvc.perform(adjust(token, "mysql-seed", adjustBody(userId, "SC", "CREDIT", "8.00", "seed")))
                .andExpect(status().isOk());
        mockMvc.perform(internalHold(userId, "2.00", "redeem-mysql-iso")).andExpect(status().isOk());
        MvcResult held = mockMvc.perform(adjust(token, "mysql-hold", adjustBody(userId, "SC", "HOLD", "3.00", "hold")))
                .andExpect(status().isOk())
                .andReturn();
        Number adminHoldId = JsonPath.read(held.getResponse().getContentAsString(), "$.data.holdId");
        long redeemHoldId = redeemHoldId(userId);
        mockMvc.perform(adjust(token, "mysql-rel-redeem", releaseBody(userId, redeemHoldId, "1.00", "no")))
                .andExpect(status().isNotFound());
        mockMvc.perform(adjust(token, "mysql-rel-admin", releaseBody(userId, adminHoldId.longValue(), "1.00", "yes")))
                .andExpect(status().isOk());
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        assertEquals(400L, available(container, db, userId, "SC"));
        assertEquals(400L, frozen(container, db, userId, "SC"));
        assertEquals(
                1,
                count(
                        container,
                        "SELECT COUNT(*) FROM " + db
                                + ".wallet_idempotent WHERE user_id = ? AND biz_type = 'ADMIN_HOLD'",
                        userId));
        assertEquals(
                1,
                count(
                        container,
                        "SELECT COUNT(*) FROM " + db
                                + ".wallet_idempotent WHERE user_id = ? AND biz_type = 'REDEEM_HOLD'",
                        userId));
    }

    @Test
    void exceptionProcessDoesNotChangeBalanceAndQueryUsesIndex() throws Exception {
        String token = login();
        long userId = 832L;
        walletStore.openIfAbsent(userId);
        mockMvc.perform(adjust(token, "mysql-ex-seed", adjustBody(userId, "SC", "CREDIT", "4.00", "seed")))
                .andExpect(status().isOk());
        mockMvc.perform(adminGet("/api/admin/wallet/exception", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isEmpty());
        long exceptionId = exceptionStore.insertPending(userId, "SC", "RECON_DIFF", "mysql-seed");
        mockMvc.perform(adminPost("/api/admin/wallet/exception", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exceptionId\":" + exceptionId + ",\"action\":\"IGNORED\",\"reason\":\"skip\"}"))
                .andExpect(status().isOk());
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        assertEquals(400L, available(container, db, userId, "SC"));
        assertEquals(0L, frozen(container, db, userId, "SC"));
        assertEquals(1, countAdmin("SELECT COUNT(*) FROM wallet_exception WHERE exception_id = ?", exceptionId));
        assertEquals(1, countAdmin("SELECT COUNT(*) FROM wallet_exception_action WHERE exception_id = ?", exceptionId));
        assertExplainNotAll("EXPLAIN SELECT exception_id, user_id, currency, exception_type, status, detail"
                + " FROM wallet_exception WHERE exception_id > 0 ORDER BY exception_id LIMIT 20");
        assertEquals("READ-COMMITTED", isolation(WALLET0_MYSQL));
    }

    @Test
    void debitThatWouldGoNegativeKeepsBalance() throws Exception {
        String token = login();
        long userId = 896L;
        walletStore.openIfAbsent(userId);
        mockMvc.perform(adjust(token, "mysql-neg-seed", adjustBody(userId, "GC", "CREDIT", "2", "seed")))
                .andExpect(status().isOk());
        mockMvc.perform(adjust(token, "mysql-neg", adjustBody(userId, "GC", "DEBIT", "3", "too-much")))
                .andExpect(status().isConflict());
        assertEquals(2L, available(containerOf(userId), logicalDb(userId), userId, "GC"));
    }

    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"admin\",\"password\":\"AdminPass1\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private long redeemHoldId(long userId) throws Exception {
        MvcResult held = mockMvc.perform(internalHold(userId, "2.00", "redeem-mysql-iso"))
                .andExpect(status().isOk())
                .andReturn();
        Number holdId = JsonPath.read(held.getResponse().getContentAsString(), "$.data.hold_id");
        return holdId.longValue();
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder internalHold(
            long userId, String amount, String redeemOrderId) {
        return post("/api/internal/wallet/hold")
                .header(AuthHeaders.INTERNAL_TOKEN, "test-internal-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"user_id\":" + userId + ",\"amount\":" + amount + ",\"redeem_order_id\":\"" + redeemOrderId
                        + "\"}");
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder adminGet(
            String path, String token) {
        return get(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder adminPost(
            String path, String token) {
        return post(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder adjust(
            String token, String idemKey, String body) {
        return adminPost("/api/admin/wallet/adjust", token)
                .header(AuthHeaders.IDEMPOTENCY_KEY, idemKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private static String adjustBody(long userId, String currency, String action, String amount, String reason) {
        return "{\"userId\":"
                + userId
                + ",\"currency\":\""
                + currency
                + "\",\"action\":\""
                + action
                + "\",\"amount\":"
                + amount
                + ",\"reason\":\""
                + reason
                + "\"}";
    }

    private static String releaseBody(long userId, long holdId, String amount, String reason) {
        return "{\"userId\":"
                + userId
                + ",\"currency\":\"SC\",\"action\":\"RELEASE\",\"amount\":"
                + amount
                + ",\"reason\":\""
                + reason
                + "\",\"holdId\":"
                + holdId
                + "}";
    }

    private static void initSchemas() throws Exception {
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V6__admin.sql"));
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V7__auth_config.sql"));
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V12__admin_user_permissions.sql"));
        applySql(ADMIN_MYSQL, "config_db", Path.of("..", "sql", "mysql", "V13__wallet_admin.sql"));
        executeAsRoot(WALLET0_MYSQL, "CREATE DATABASE IF NOT EXISTS wallet_00");
        executeAsRoot(WALLET1_MYSQL, "CREATE DATABASE IF NOT EXISTS wallet_32");
        executeAsRoot(WALLET0_MYSQL, "GRANT ALL ON wallet_00.* TO 'game'@'%'");
        executeAsRoot(WALLET1_MYSQL, "GRANT ALL ON wallet_32.* TO 'game'@'%'");
        applySql(WALLET0_MYSQL, "wallet_00", Path.of("..", "sql", "mysql", "V3__wallet_logical.sql"));
        applySql(WALLET0_MYSQL, "wallet_00", Path.of("..", "sql", "mysql", "V4__wallet_preference.sql"));
        applySql(WALLET1_MYSQL, "wallet_32", Path.of("..", "sql", "mysql", "V3__wallet_logical.sql"));
        applySql(WALLET1_MYSQL, "wallet_32", Path.of("..", "sql", "mysql", "V4__wallet_preference.sql"));
    }

    private static String logicalDb(long userId) {
        return LogicalShard.databaseName(userId);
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
        if (container == ADMIN_MYSQL) {
            return ADMIN_MYSQL.getJdbcUrl();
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

    private static int countAdmin(String sql, long id) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        ADMIN_MYSQL.getJdbcUrl(), ADMIN_MYSQL.getUsername(), ADMIN_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private static long available(MySQLContainer container, String db, long userId, String currency)
            throws SQLException {
        return balance(container, db, userId, currency, "available");
    }

    private static long frozen(MySQLContainer container, String db, long userId, String currency) throws SQLException {
        return balance(container, db, userId, currency, "frozen");
    }

    private static long balance(MySQLContainer container, String db, long userId, String currency, String column)
            throws SQLException {
        String sql = "SELECT " + column + " FROM " + db + ".wallet_account WHERE user_id = ? AND currency = ?";
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, currency);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    private static String reasonOf(MySQLContainer container, String db, long userId) throws SQLException {
        String sql = "SELECT reason FROM " + db + ".wallet_idempotent WHERE user_id = ? AND biz_type = 'MANUAL_ADJUST'";
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getString(1);
            }
        }
    }

    private static void assertExplainNotAll(String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        ADMIN_MYSQL.getJdbcUrl(), ADMIN_MYSQL.getUsername(), ADMIN_MYSQL.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            String type = resultSet.getString("type");
            assertTrue(!"ALL".equalsIgnoreCase(type));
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
