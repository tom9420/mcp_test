package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.shard.routing.LogicalShard;
import com.gameapi.user.service.UserRestrictionStore;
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

/** Testcontainers MySQL 下的后台用户查询、限制与冻结只读验收。 */
@SpringBootTest(
        properties = {
            "game.wallet.store=mysql",
            "game.user.id-worker-id=11",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token",
            "game.admin.jwt-secret=test-only-admin-jwt-secret-not-for-prod",
            "game.admin.bootstrap-username=admin",
            "game.admin.bootstrap-password=AdminPass1"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlAdminUserStoreTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String USER_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    private static final int CONCURRENT_CALLS = 8;

    private static final int PRIMARY0_SHARD_END = 32;

    private static final int LOGICAL_SHARD_COUNT = 64;

    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", USER_ISOLATION_CMD);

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
            .withCommand("mysqld", USER_ISOLATION_CMD);

    @Container
    private static final MySQLContainer WALLET1_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("wallet_root")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", USER_ISOLATION_CMD);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRestrictionStore restrictionStore;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        initSchemas();
        registry.add("game.user-db.jdbc-url", USER_MYSQL::getJdbcUrl);
        registry.add("game.user-db.username", USER_MYSQL::getUsername);
        registry.add("game.user-db.password", USER_MYSQL::getPassword);
        registry.add("game.admin-db.jdbc-url", ADMIN_MYSQL::getJdbcUrl);
        registry.add("game.admin-db.username", ADMIN_MYSQL::getUsername);
        registry.add("game.admin-db.password", ADMIN_MYSQL::getPassword);
        registry.add("game.wallet.primary0.jdbc-url", () -> walletUrl(WALLET0_MYSQL));
        registry.add("game.wallet.primary0.username", WALLET0_MYSQL::getUsername);
        registry.add("game.wallet.primary0.password", WALLET0_MYSQL::getPassword);
        registry.add("game.wallet.primary1.jdbc-url", () -> walletUrl(WALLET1_MYSQL));
        registry.add("game.wallet.primary1.username", WALLET1_MYSQL::getUsername);
        registry.add("game.wallet.primary1.password", WALLET1_MYSQL::getPassword);
    }

    @Test
    void restrictionUniqueKeyAndListExplainUseIndexes() throws Exception {
        long userId = createUser("mysql-admin-user");
        String token = adminLogin();
        mockMvc.perform(adminPost("/admin/user/status/update", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restrictBody(userId, "WITHDRAW", "ACTIVE", "risk-hold", 120L)))
                .andExpect(status().isOk());
        mockMvc.perform(adminPost("/admin/user/status/update", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restrictBody(userId, "WITHDRAW", "ACTIVE", "risk-hold", 120L)))
                .andExpect(status().isOk());
        assertEquals(1, countRestrictions(userId));
        concurrentFirstWrite(userId);
        assertEquals(1, countRestrictions(userId, "GAME"));
        assertExplainNotAll("SELECT user_id, register_method, phone, email, status, created_at "
                + "FROM user_account WHERE user_id = " + userId);
        assertExplainNotAll("SELECT user_id, register_method, phone, email, status, created_at "
                + "FROM user_account WHERE status = 1 ORDER BY created_at DESC, user_id DESC LIMIT 0, 20");
        mockMvc.perform(adminGet("/admin/user/detail", token).param("userId", Long.toString(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profile.accountStatus").value("RESTRICTED"));
        restrictionStore.listActive(userId);
    }

    @Test
    void freezeQueryReadsOnlyUserShard() throws Exception {
        long userId = createUser("mysql-freeze-user");
        openWallet(userId);
        credit(userId, "8.00");
        hold(userId, "3.00", "redeem-mysql-1");
        String token = adminLogin();
        mockMvc.perform(adminGet("/admin/user/internal-freeze", token).param("userId", Long.toString(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.internalFreeze").value("3.00"));
        String db = LogicalShard.databaseName(userId);
        MySQLContainer container = LogicalShard.indexOf(userId) < PRIMARY0_SHARD_END ? WALLET0_MYSQL : WALLET1_MYSQL;
        assertExplainNotAll(
                container,
                "SELECT id, biz_type, biz_id, amount, direction, status, reason, created_at FROM " + db
                        + ".wallet_idempotent WHERE user_id = " + userId
                        + " AND direction IN (3, 4) AND status = 2 ORDER BY created_at DESC, id DESC"
                        + " LIMIT 20 OFFSET 0");
    }

    @Test
    void freezeQueryPagesInSql() throws Exception {
        long userId = createUser("mysql-freeze-page");
        openWallet(userId);
        credit(userId, "8.00");
        hold(userId, "2.00", "redeem-mysql-page-1");
        hold(userId, "3.00", "redeem-mysql-page-2");
        String token = adminLogin();
        mockMvc.perform(adminGet("/admin/user/internal-freeze", token)
                        .param("userId", Long.toString(userId))
                        .param("page", "1")
                        .param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list.length()").value(1))
                .andExpect(jsonPath("$.data.list[0].amount").value("3.00"));
        mockMvc.perform(adminGet("/admin/user/internal-freeze", token)
                        .param("userId", Long.toString(userId))
                        .param("page", "2")
                        .param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list.length()").value(1))
                .andExpect(jsonPath("$.data.list[0].amount").value("2.00"));
        String db = LogicalShard.databaseName(userId);
        MySQLContainer container = LogicalShard.indexOf(userId) < PRIMARY0_SHARD_END ? WALLET0_MYSQL : WALLET1_MYSQL;
        assertEquals(
                1,
                countRows(
                        container,
                        "SELECT id FROM " + db + ".wallet_idempotent WHERE user_id = " + userId
                                + " AND direction IN (3, 4) AND status = 2 ORDER BY created_at DESC, id DESC"
                                + " LIMIT 1 OFFSET 1"));
        assertExplainNotAll(
                container,
                "SELECT id, biz_type, biz_id, result_code, amount, direction, reason, created_at FROM " + db
                        + ".wallet_idempotent WHERE user_id = " + userId
                        + " AND direction IN (3, 4) AND status = 2 ORDER BY created_at DESC, id DESC"
                        + " LIMIT 1 OFFSET 1");
    }

    private void concurrentFirstWrite(long userId) throws Exception {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                CONCURRENT_CALLS,
                CONCURRENT_CALLS,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(CONCURRENT_CALLS));
        try {
            List<Callable<Integer>> tasks = new ArrayList<>();
            String token = adminLogin();
            for (int i = 0; i < CONCURRENT_CALLS; i++) {
                tasks.add(() -> mockMvc.perform(adminPost("/admin/user/status/update", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(restrictBody(userId, "GAME", "ACTIVE", "same-game", 90L)))
                        .andReturn()
                        .getResponse()
                        .getStatus());
            }
            for (Future<Integer> future : pool.invokeAll(tasks)) {
                assertEquals(200, future.get());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private long createUser(String loginName) throws Exception {
        MvcResult created = mockMvc.perform(post("/internal/users")
                        .header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        return userId.longValue();
    }

    private void openWallet(long userId) throws Exception {
        mockMvc.perform(post("/internal/wallet/open")
                        .header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk());
    }

    private void credit(long userId, String amount) throws Exception {
        mockMvc.perform(post("/api/internal/wallet/credit")
                        .header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":" + userId + ",\"currency\":\"SC\",\"amount\":" + amount
                                + ",\"source_id\":\"src-mysql-admin-" + userId
                                + "\",\"idempotency_key\":\"idem-mysql-admin-"
                                + userId + "\"}"))
                .andExpect(status().isOk());
    }

    private void hold(long userId, String amount, String redeemOrderId) throws Exception {
        mockMvc.perform(post("/api/internal/wallet/hold")
                        .header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":" + userId + ",\"amount\":" + amount + ",\"redeem_order_id\":\""
                                + redeemOrderId + "\"}"))
                .andExpect(status().isOk());
    }

    private String adminLogin() throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"admin\",\"password\":\"AdminPass1\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private int countRestrictions(long userId) throws SQLException {
        return countRestrictions(userId, "WITHDRAW");
    }

    private int countRestrictions(long userId, String type) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(restriction_id) FROM user_restriction WHERE user_id = ? AND restriction_type = ?")) {
            statement.setLong(1, userId);
            statement.setString(2, type);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private int countRows(MySQLContainer container, String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        walletUrl(container), container.getUsername(), container.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {
            int rows = 0;
            while (resultSet.next()) {
                rows++;
            }
            return rows;
        }
    }

    private void assertExplainNotAll(String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("EXPLAIN " + sql)) {
            assertTrue(resultSet.next());
            assertTrue(!"ALL".equalsIgnoreCase(resultSet.getString("type")));
        }
    }

    private void assertExplainNotAll(MySQLContainer container, String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                        walletUrl(container), container.getUsername(), container.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("EXPLAIN " + sql)) {
            assertTrue(resultSet.next());
            assertTrue(!"ALL".equalsIgnoreCase(resultSet.getString("type")));
        }
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder adminGet(
            String path, String token) {
        return get(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder adminPost(
            String path, String token) {
        return post(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static String restrictBody(long userId, String type, String status, String reason, long duration) {
        return "{\"userId\":" + userId + ",\"restrictionType\":\"" + type + "\",\"status\":\"" + status
                + "\",\"reason\":\"" + reason + "\",\"duration\":" + duration + "}";
    }

    private static void initSchemas() throws Exception {
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V1__user.sql"));
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V9__user_login.sql"));
        applySql(USER_MYSQL, "user_db", Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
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
        createRemainingWalletSchemas();
    }

    private static void createRemainingWalletSchemas() throws Exception {
        for (int shard = 0; shard < LOGICAL_SHARD_COUNT; shard++) {
            if (shard == 0 || shard == PRIMARY0_SHARD_END) {
                continue;
            }
            MySQLContainer container = shard < PRIMARY0_SHARD_END ? WALLET0_MYSQL : WALLET1_MYSQL;
            String database = String.format("wallet_%02d", shard);
            executeAsRoot(container, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            executeAsRoot(container, "GRANT ALL ON `" + database + "`.* TO 'game'@'%'");
            applySql(container, database, Path.of("..", "sql", "mysql", "V3__wallet_logical.sql"));
            applySql(container, database, Path.of("..", "sql", "mysql", "V4__wallet_preference.sql"));
        }
    }

    private static String walletUrl(MySQLContainer container) {
        return "jdbc:mysql://"
                + container.getHost()
                + ":"
                + container.getMappedPort(MySQLContainer.MYSQL_PORT)
                + "/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"
                + "&sessionVariables=transaction_isolation='READ-COMMITTED'";
    }

    private static void applySql(MySQLContainer container, String database, Path sqlFile) throws Exception {
        String sql = Files.readString(sqlFile);
        try (Connection connection = DriverManager.getConnection(
                        container == USER_MYSQL || container == ADMIN_MYSQL
                                ? container.getJdbcUrl()
                                : walletUrl(container),
                        MYSQL_ROOT,
                        container.getPassword());
                Statement statement = connection.createStatement()) {
            if (container != USER_MYSQL && container != ADMIN_MYSQL) {
                statement.execute("USE `" + database + "`");
            }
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
                        DriverManager.getConnection(walletUrl(container), MYSQL_ROOT, container.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
