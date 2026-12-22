package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

/** Testcontainers MySQL 下的内部资金入账、扣减、冻结与释放。 */
@SpringBootTest(
        properties = {
            "game.wallet.store=mysql",
            "game.user.id-worker-id=4",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlWalletFundsTest {

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
            .withUsername("game")
            .withPassword("test-mysql-secret");

    @Container
    private static final MySQLContainer WALLET0_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("wallet_root")
            .withUsername("game")
            .withPassword("test-mysql-secret");

    @Container
    private static final MySQLContainer WALLET1_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("wallet_root")
            .withUsername("game")
            .withPassword("test-mysql-secret");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WalletStore walletStore;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        initSchemas();
        registry.add("game.user-db.jdbc-url", USER_MYSQL::getJdbcUrl);
        registry.add("game.user-db.username", USER_MYSQL::getUsername);
        registry.add("game.user-db.password", USER_MYSQL::getPassword);
        registry.add("game.wallet.primary0.jdbc-url", () -> serverUrl(WALLET0_MYSQL));
        registry.add("game.wallet.primary0.username", WALLET0_MYSQL::getUsername);
        registry.add("game.wallet.primary0.password", WALLET0_MYSQL::getPassword);
        registry.add("game.wallet.primary1.jdbc-url", () -> serverUrl(WALLET1_MYSQL));
        registry.add("game.wallet.primary1.username", WALLET1_MYSQL::getUsername);
        registry.add("game.wallet.primary1.password", WALLET1_MYSQL::getPassword);
    }

    @Test
    void creditWritesLedgerAndZeroAmountDoesNot() throws Exception {
        long userId = openShardUser(64L);
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "6.00", "src-m1", "idem-m1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance_after").value("6.00"));
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "6.00", "src-m1", "idem-m1")))
                .andExpect(status().isOk());
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "0.00", "src-m0", "idem-m0")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ledger_id").doesNotExist());
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        assertEquals(1, count(container, "SELECT COUNT(*) FROM " + db + ".wallet_ledger WHERE user_id = ?", userId));
        assertEquals(600L, available(container, db, userId, "SC"));
    }

    @Test
    void holdPartialReleaseAndMismatchKeepLedgerConsistent() throws Exception {
        long userId = openShardUser(128L);
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "5.00", "src-m2", "idem-m2")))
                .andExpect(status().isOk());
        MvcResult held = mockMvc.perform(internal(post("/api/internal/wallet/hold"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":" + userId + ",\"amount\":3.00,\"redeem_order_id\":\"redeem-m2\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number holdId = JsonPath.read(held.getResponse().getContentAsString(), "$.data.hold_id");
        mockMvc.perform(internal(post("/api/internal/wallet/release"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(releaseBody(userId, holdId.longValue(), "1.00", "part", "rel-m2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locked_sc_balance").value("2.00"));
        mockMvc.perform(internal(post("/api/internal/wallet/hold"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":" + userId + ",\"amount\":3.00,\"redeem_order_id\":\"redeem-m2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locked_sc_balance").value("3.00"));
        mockMvc.perform(internal(post("/api/internal/wallet/release"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(releaseBody(userId, holdId.longValue(), "1.00", "part", "rel-m2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locked_sc_balance").value("2.00"));
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "9.00", "src-m2b", "idem-m2")))
                .andExpect(status().isConflict());
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        assertEquals(300L, available(container, db, userId, "SC"));
        assertEquals(200L, frozen(container, db, userId, "SC"));
        assertEquals(3, count(container, "SELECT COUNT(*) FROM " + db + ".wallet_ledger WHERE user_id = ?", userId));
    }

    @Test
    void unopenedWalletDoesNotInsertAccount() throws Exception {
        long userId = 192L;
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "GC", "1", "src-m3", "idem-m3")))
                .andExpect(status().isNotFound());
        String db = logicalDb(userId);
        assertEquals(
                0,
                count(containerOf(userId), "SELECT COUNT(*) FROM " + db + ".wallet_account WHERE user_id = ?", userId));
    }

    private long openShardUser(long userId) {
        walletStore.openIfAbsent(userId);
        return userId;
    }

    private static String creditBody(long userId, String currency, String amount, String sourceId, String idem) {
        return "{\"user_id\":"
                + userId
                + ",\"currency\":\""
                + currency
                + "\",\"amount\":"
                + amount
                + ",\"source_id\":\""
                + sourceId
                + "\",\"idempotency_key\":\""
                + idem
                + "\"}";
    }

    private static String releaseBody(long userId, long holdId, String amount, String reason, String idem) {
        return "{\"user_id\":"
                + userId
                + ",\"hold_id\":"
                + holdId
                + ",\"amount\":"
                + amount
                + ",\"reason\":\""
                + reason
                + "\",\"idempotency_key\":\""
                + idem
                + "\"}";
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder internal(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }

    private static void initSchemas() throws Exception {
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V1__user.sql"));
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
        return "jdbc:mysql://"
                + container.getHost()
                + ":"
                + container.getMappedPort(MySQLContainer.MYSQL_PORT)
                + "/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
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
}
