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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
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

    private static final String WALLET_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    private static final int CONCURRENT_CALLS = 8;

    private static final int FROZEN_ACCOUNT_STATUS = 2;

    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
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

    @Test
    void walletIsolationIsReadCommitted() throws Exception {
        assertEquals("READ-COMMITTED", isolation(WALLET0_MYSQL));
        assertEquals("READ-COMMITTED", isolation(WALLET1_MYSQL));
    }

    @Test
    void reusedReleaseKeyOnDifferentHoldReturnsConflict() throws Exception {
        long userId = openShardUser(256L);
        creditOk(userId, "8.00", "src-rel-a", "idem-rel-a");
        long firstHold = holdOk(userId, "2.00", "redeem-rel-a");
        long secondHold = holdOk(userId, "2.00", "redeem-rel-b");
        mockMvc.perform(internal(post("/api/internal/wallet/release"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(releaseBody(userId, firstHold, "1.00", "part", "rel-shared")))
                .andExpect(status().isOk());
        mockMvc.perform(internal(post("/api/internal/wallet/release"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(releaseBody(userId, secondHold, "1.00", "part", "rel-shared")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"));
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        assertEquals(500L, available(container, db, userId, "SC"));
        assertEquals(300L, frozen(container, db, userId, "SC"));
        assertEquals("part", textValue(container, db, userId, "rel-shared", "reason"));
        assertEquals(Long.toString(firstHold), textValue(container, db, userId, "rel-shared", "result_code"));
    }

    @Test
    void zeroCreditThenZeroDebitOnSameKeyReturnsConflict() throws Exception {
        long userId = openShardUser(320L);
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "0.00", "src-zero-c", "idem-zero")))
                .andExpect(status().isOk());
        mockMvc.perform(internal(post("/api/internal/wallet/debit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "0.00", "src-zero-d", "idem-zero")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"));
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        assertEquals(0L, available(container, db, userId, "SC"));
        assertEquals(1, directionOf(container, db, userId, "idem-zero"));
        assertEquals("src-zero-c", textValue(container, db, userId, "idem-zero", "biz_id"));
    }

    @Test
    void concurrentDebitReleaseAndRetriesWriteLedgerOnce() throws Exception {
        long userId = openShardUser(384L);
        creditOk(userId, "8.00", "src-conc", "idem-conc-c");
        runConcurrent(() -> {
            debitOnce(userId, "0.50", "src-conc-d", "idem-conc-d");
            return null;
        });
        long holdId = holdOk(userId, "4.00", "redeem-conc");
        runConcurrent(() -> {
            releaseOnce(userId, holdId, "0.25", "part", "rel-conc");
            return null;
        });
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        assertEquals(375L, available(container, db, userId, "SC"));
        assertEquals(375L, frozen(container, db, userId, "SC"));
        assertEquals(4, count(container, "SELECT COUNT(*) FROM " + db + ".wallet_ledger WHERE user_id = ?", userId));
    }

    @Test
    void nonNormalAccountIsRejectedWithoutBalanceChange() throws Exception {
        long userId = openShardUser(448L);
        creditOk(userId, "3.00", "src-st", "idem-st");
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        updateStatus(container, db, userId, FROZEN_ACCOUNT_STATUS);
        mockMvc.perform(internal(post("/api/internal/wallet/debit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "1.00", "src-st-d", "idem-st-d")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WALLET_ACCOUNT_STATUS_INVALID"));
        assertEquals(300L, available(container, db, userId, "SC"));
    }

    @Test
    void ledgerConflictRollsBackBalanceAndIdempotentRow() throws Exception {
        long userId = openShardUser(512L);
        creditOk(userId, "4.00", "src-rb-seed", "idem-rb-seed");
        String db = logicalDb(userId);
        MySQLContainer container = containerOf(userId);
        insertLedgerConflict(container, db, userId, "src-rb");
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "1.00", "src-rb", "idem-rb")))
                .andExpect(status().isConflict());
        assertEquals(400L, available(container, db, userId, "SC"));
        assertEquals(
                0,
                count(
                        container,
                        "SELECT COUNT(*) FROM " + db + ".wallet_idempotent WHERE user_id = ? AND idem_key = 'idem-rb'",
                        userId));
    }

    @Test
    void repeatedSourceIdWithDifferentKeyIsRejected() throws Exception {
        long userId = openShardUser(576L);
        creditOk(userId, "2.00", "src-dup", "idem-dup-1");
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", "2.00", "src-dup", "idem-dup-2")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"));
        assertEquals(200L, available(containerOf(userId), logicalDb(userId), userId, "SC"));
    }

    private long openShardUser(long userId) {
        walletStore.openIfAbsent(userId);
        return userId;
    }

    private void creditOk(long userId, String amount, String sourceId, String idem) throws Exception {
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", amount, sourceId, idem)))
                .andExpect(status().isOk());
    }

    private long holdOk(long userId, String amount, String redeemOrderId) throws Exception {
        MvcResult held = mockMvc.perform(internal(post("/api/internal/wallet/hold"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":"
                                + userId
                                + ",\"amount\":"
                                + amount
                                + ",\"redeem_order_id\":\""
                                + redeemOrderId
                                + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number holdId = JsonPath.read(held.getResponse().getContentAsString(), "$.data.hold_id");
        return holdId.longValue();
    }

    private void debitOnce(long userId, String amount, String sourceId, String idem) throws Exception {
        mockMvc.perform(internal(post("/api/internal/wallet/debit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "SC", amount, sourceId, idem)))
                .andExpect(status().isOk());
    }

    private void releaseOnce(long userId, long holdId, String amount, String reason, String idem) throws Exception {
        mockMvc.perform(internal(post("/api/internal/wallet/release"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(releaseBody(userId, holdId, amount, reason, idem)))
                .andExpect(status().isOk());
    }

    private void runConcurrent(Callable<Void> call) throws Exception {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                CONCURRENT_CALLS,
                CONCURRENT_CALLS,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(CONCURRENT_CALLS));
        try {
            List<Future<Void>> futures = new ArrayList<>(CONCURRENT_CALLS);
            for (int i = 0; i < CONCURRENT_CALLS; i++) {
                futures.add(pool.submit(call));
            }
            for (Future<Void> future : futures) {
                future.get(30L, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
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

    private static String textValue(MySQLContainer container, String db, long userId, String idemKey, String column)
            throws SQLException {
        String sql = "SELECT " + column + " FROM " + db + ".wallet_idempotent WHERE user_id = ? AND idem_key = ?";
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, idemKey);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getString(1);
            }
        }
    }

    private static int directionOf(MySQLContainer container, String db, long userId, String idemKey)
            throws SQLException {
        String sql = "SELECT direction FROM " + db + ".wallet_idempotent WHERE user_id = ? AND idem_key = ?";
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, idemKey);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private static void updateStatus(MySQLContainer container, String db, long userId, int status) throws SQLException {
        String sql = "UPDATE " + db + ".wallet_account SET status = ? WHERE user_id = ?";
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, status);
            statement.setLong(2, userId);
            statement.executeUpdate();
        }
    }

    private static void insertLedgerConflict(MySQLContainer container, String db, long userId, String bizId)
            throws SQLException {
        String sql = "INSERT INTO "
                + db
                + ".wallet_ledger (ledger_id, user_id, currency, biz_type, biz_id, direction, amount,"
                + " available_after, frozen_after, created_at) VALUES (?, ?, 'SC', 'CREDIT', ?, 1, 1, 0, 0, UTC_TIMESTAMP(3))";
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, 9_001_001L);
            statement.setLong(2, userId);
            statement.setString(3, bizId);
            statement.executeUpdate();
        }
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
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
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
        if (container == USER_MYSQL) {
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
