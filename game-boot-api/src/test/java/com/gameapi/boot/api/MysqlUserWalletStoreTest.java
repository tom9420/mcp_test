package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.enums.WalletCurrency;
import com.gameapi.shard.routing.LogicalShard;
import com.gameapi.shard.routing.PhysicalShardMapping;
import com.gameapi.user.service.UserStore;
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

/** Testcontainers MySQL 下的用户与钱包持久化验收。 */
@SpringBootTest(
        properties = {
            "game.wallet.store=mysql",
            "game.user.id-worker-id=3",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlUserWalletStoreTest {

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final int PRIMARY0_SHARD = 0;

    private static final int PRIMARY1_SHARD = 32;

    private static final int OPEN_ACCOUNT_ROWS = 2;

    private static final int OVERSIZE_HASH_LENGTH = 300;

    /** 用户库容器。 */
    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
            .withUsername("game")
            .withPassword("test-mysql-secret");

    private static final String WALLET_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    /** 钱包主库 0 容器。 */
    @Container
    private static final MySQLContainer WALLET0_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("wallet_root")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", WALLET_ISOLATION_CMD);

    /** 钱包主库 1 容器。 */
    @Container
    private static final MySQLContainer WALLET1_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("wallet_root")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", WALLET_ISOLATION_CMD);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserStore userStore;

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
    void userCreateAndReadRoundTrip() throws Exception {
        String loginName = "mysql-read-write-user";
        long userId = createUser(loginName);
        assertEquals(loginName, userStore.findById(userId).orElseThrow().getLoginName());
        assertEquals(1, countUserRows(loginName));
        assertTrue(userStore.findPasswordHash(userId).isPresent());
    }

    @Test
    void duplicateLoginNameReturnsConflict() throws Exception {
        String loginName = "mysql-duplicate-user";
        createUser(loginName);
        mockMvc.perform(internal(post("/internal/users"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
        assertEquals(1, countUserRows(loginName));
    }

    @Test
    void walletWritesRouteToMappedPrimaryAndLogicalDatabase() throws Exception {
        long primary0User = userIdForShard(PRIMARY0_SHARD);
        long primary1User = userIdForShard(PRIMARY1_SHARD);
        walletStore.openIfAbsent(primary0User);
        walletStore.openIfAbsent(primary1User);

        assertEquals(PhysicalShardMapping.PRIMARY_0, PhysicalShardMapping.primaryId(primary0User));
        assertEquals(PhysicalShardMapping.PRIMARY_1, PhysicalShardMapping.primaryId(primary1User));
        assertEquals(OPEN_ACCOUNT_ROWS, countWalletAccounts(WALLET0_MYSQL, "wallet_00", primary0User));
        assertEquals(0, countWalletAccounts(WALLET1_MYSQL, "wallet_32", primary0User));
        assertEquals(OPEN_ACCOUNT_ROWS, countWalletAccounts(WALLET1_MYSQL, "wallet_32", primary1User));
        assertEquals(0, countWalletAccounts(WALLET0_MYSQL, "wallet_00", primary1User));
        assertEquals(WalletCurrency.GC, walletStore.load(primary0User).getCurrentCurrency());
    }

    @Test
    void dynamicTableNameWritesQualifiedWalletTables() throws Exception {
        long userId = userIdForShard(PRIMARY0_SHARD) + LogicalShard.COUNT;
        while (LogicalShard.indexOf(userId) != PRIMARY0_SHARD) {
            userId++;
        }
        walletStore.openIfAbsent(userId);
        assertEquals(
                OPEN_ACCOUNT_ROWS,
                countQualified(
                        WALLET0_MYSQL, "SELECT COUNT(*) FROM wallet_00.wallet_account WHERE user_id = ?", userId));
        assertEquals(
                1,
                countQualified(
                        WALLET0_MYSQL, "SELECT COUNT(*) FROM wallet_00.wallet_preference WHERE user_id = ?", userId));
        assertFalse(unqualifiedWalletAccountVisible(WALLET0_MYSQL));
    }

    @Test
    void userCreateRollsBackWhenCredentialInsertFails() {
        String loginName = "mysql-rollback-user";
        String oversizeHash = "x".repeat(OVERSIZE_HASH_LENGTH);
        assertThrows(RuntimeException.class, () -> userStore.create(loginName, oversizeHash));
        assertEquals(0, countUserRows(loginName));
    }

    @Test
    void walletOpenRollsBackWhenPreferenceWriteFails() throws Exception {
        long userId = userIdForShard(PRIMARY0_SHARD) + LogicalShard.COUNT + LogicalShard.COUNT;
        while (LogicalShard.indexOf(userId) != PRIMARY0_SHARD) {
            userId++;
        }
        execute(WALLET0_MYSQL, "DROP TABLE wallet_00.wallet_preference");
        long failingUserId = userId;
        try {
            assertThrows(RuntimeException.class, () -> walletStore.openIfAbsent(failingUserId));
            assertEquals(0, countWalletAccounts(WALLET0_MYSQL, "wallet_00", failingUserId));
        } finally {
            applySql(WALLET0_MYSQL, "wallet_00", Path.of("..", "sql", "mysql", "V4__wallet_preference.sql"));
            executeAsRoot(WALLET0_MYSQL, "GRANT ALL ON wallet_00.* TO 'game'@'%'");
        }
    }

    private long createUser(String loginName) throws Exception {
        MvcResult created = mockMvc.perform(internal(post("/internal/users"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\",\"password\":\"Secret123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        return userId.longValue();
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

    private static void execute(MySQLContainer container, String sql) throws SQLException {
        executeAsRoot(container, sql);
    }

    private static void executeAsRoot(MySQLContainer container, String sql) throws SQLException {
        try (Connection connection =
                        DriverManager.getConnection(serverUrl(container), MYSQL_ROOT, container.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private int countUserRows(String loginName) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement =
                        connection.prepareStatement("SELECT COUNT(*) FROM user_account WHERE login_name = ?")) {
            statement.setString(1, loginName);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static int countWalletAccounts(MySQLContainer container, String database, long userId) throws SQLException {
        return countQualified(
                container, "SELECT COUNT(*) FROM " + database + ".wallet_account WHERE user_id = ?", userId);
    }

    private static int countQualified(MySQLContainer container, String sql, long userId) throws SQLException {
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

    private static boolean unqualifiedWalletAccountVisible(MySQLContainer container) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        serverUrl(container), container.getUsername(), container.getPassword());
                Statement statement = connection.createStatement()) {
            try (ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM wallet_account")) {
                resultSet.next();
                return resultSet.getInt(1) > 0;
            } catch (SQLException ex) {
                return false;
            }
        }
    }

    private static long userIdForShard(int shard) {
        long userId = 1L;
        while (LogicalShard.indexOf(userId) != shard) {
            userId++;
        }
        return userId;
    }
}
