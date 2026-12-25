package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.BankCardApiCodes;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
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

/** Testcontainers MySQL 下的绑卡唯一键、密文落库与并发。 */
@SpringBootTest(
        properties = {
            "game.user.id-worker-id=11",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlBankCardStoreTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String DEVICE = "device-mysql-bank";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String USER_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    private static final String HOLDER = "Jane Doe";

    private static final String BANK_NAME = "Chase";

    private static final String ROUTING = "021000021";

    private static final String ACCOUNT = "123456789012";

    private static final int CONCURRENT_THREADS = 8;

    private static final int HTTP_OK = 200;

    private static final int HTTP_CONFLICT = 409;

    private static final int HTTP_SERVER_ERROR = 500;

    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", USER_ISOLATION_CMD);

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        applySql(Path.of("..", "sql", "mysql", "V1__user.sql"));
        applySql(Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applySql(Path.of("..", "sql", "mysql", "V9__user_login.sql"));
        applySql(Path.of("..", "sql", "mysql", "V10__user_bank_card.sql"));
        applySql(Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
        registry.add("game.user-db.jdbc-url", MysqlBankCardStoreTest::userJdbcUrl);
        registry.add("game.user-db.username", USER_MYSQL::getUsername);
        registry.add("game.user-db.password", USER_MYSQL::getPassword);
    }

    @BeforeEach
    void resetState() throws Exception {
        clearUserRows();
    }

    @Test
    void bindStoresCipherAndQueryUsesUniqueIndex() throws Exception {
        String token = issueToken(createInternalUser("mysql-bank-bind"));
        MvcResult bound =
                mockMvc.perform(bind(token)).andExpect(status().isOk()).andReturn();
        String cardId = JsonPath.read(bound.getResponse().getContentAsString(), "$.data.bankCardId");
        assertEquals(1, countCards());
        String cipher = readAccountCipher();
        assertFalse(cipher.contains(ACCOUNT));
        assertTrue(cipher.startsWith("v1."));
        mockMvc.perform(authed(get("/api/redeem/bank-card"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bankCardId").value(cardId))
                .andExpect(jsonPath("$.data.maskedBank.accountMasked").value("****9012"));
        long userId = readUserId();
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT bank_card_id, user_id, holder_masked, bank_name, routing_last4, account_last4 "
                        + "FROM user_bank_card WHERE user_id = " + userId));
        mockMvc.perform(bind(token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(BankCardApiCodes.BANK_CARD_ALREADY_BOUND.name()));
    }

    @Test
    void concurrentFirstBindKeepsOneCard() throws Exception {
        String token = issueToken(createInternalUser("mysql-bank-concurrent"));
        List<Integer> statuses = runConcurrent(
                index -> mockMvc.perform(bind(token)).andReturn().getResponse().getStatus());
        assertEquals(
                0, statuses.stream().filter(code -> code >= HTTP_SERVER_ERROR).count());
        assertEquals(1, countCards());
        assertTrue(statuses.stream().anyMatch(code -> code == HTTP_OK));
        assertTrue(statuses.stream().anyMatch(code -> code == HTTP_CONFLICT));
    }

    @Test
    void concurrentReplaceKeepsOnePending() throws Exception {
        String token = issueToken(createInternalUser("mysql-bank-replace"));
        MvcResult bound =
                mockMvc.perform(bind(token)).andExpect(status().isOk()).andReturn();
        String cardId = JsonPath.read(bound.getResponse().getContentAsString(), "$.data.bankCardId");
        List<Integer> statuses = runConcurrent(index -> mockMvc.perform(replace(token, cardId))
                .andReturn()
                .getResponse()
                .getStatus());
        assertEquals(
                0, statuses.stream().filter(code -> code >= HTTP_SERVER_ERROR).count());
        assertEquals(1, countPending());
        assertTrue(statuses.stream().anyMatch(code -> code == HTTP_OK));
        long userId = readUserId();
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT replace_id, user_id, bank_card_id, status "
                        + "FROM user_bank_card_replace WHERE pending_user_id = " + userId));
    }

    private long createInternalUser(String loginName) throws Exception {
        MvcResult created = mockMvc.perform(internal(post("/internal/users"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        return userId.longValue();
    }

    private String issueToken(long userId) throws Exception {
        MvcResult issued = mockMvc.perform(internal(post("/internal/auth/token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(issued.getResponse().getContentAsString(), "$.data.token");
    }

    private MockHttpServletRequestBuilder bind(String token) {
        return authed(post("/api/redeem/bank-card/bind"), token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"holder\":\""
                        + HOLDER
                        + "\",\"bankName\":\""
                        + BANK_NAME
                        + "\",\"routingNumber\":\""
                        + ROUTING
                        + "\",\"accountNumber\":\""
                        + ACCOUNT
                        + "\"}");
    }

    private MockHttpServletRequestBuilder replace(String token, String cardId) {
        return authed(post("/api/redeem/bank-card/replace-request"), token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bankCardId\":\"" + cardId + "\",\"reason\":\"lost card\"}");
    }

    private static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder builder, String token) {
        return client(builder).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "h5")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, DEVICE);
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }

    private static String userJdbcUrl() {
        String url = USER_MYSQL.getJdbcUrl();
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + "sessionVariables=transaction_isolation='READ-COMMITTED'";
    }

    private List<Integer> runConcurrent(IndexedStatusCall call) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_THREADS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < CONCURRENT_THREADS; i++) {
                int index = i;
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return call.get(index);
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(20, TimeUnit.SECONDS));
            }
            return statuses;
        } finally {
            pool.shutdownNow();
        }
    }

    private static void clearUserRows() throws Exception {
        try (Connection connection =
                        DriverManager.getConnection(USER_MYSQL.getJdbcUrl(), MYSQL_ROOT, USER_MYSQL.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("DELETE FROM user_bank_card_replace");
            statement.execute("DELETE FROM user_bank_card");
            statement.execute("DELETE FROM user_password_lock");
            statement.execute("DELETE FROM user_oauth_binding");
            statement.execute("DELETE FROM user_device");
            statement.execute("DELETE FROM user_credential");
            statement.execute("DELETE FROM user_profile");
            statement.execute("DELETE FROM user_account");
        }
    }

    private static void applySql(Path sqlFile) throws Exception {
        String sql = Files.readString(sqlFile);
        try (Connection connection =
                        DriverManager.getConnection(USER_MYSQL.getJdbcUrl(), MYSQL_ROOT, USER_MYSQL.getPassword());
                Statement statement = connection.createStatement()) {
            for (String part : sql.split(";")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    statement.execute(trimmed);
                }
            }
        }
    }

    private String explainUsesIndex(String sql) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("EXPLAIN " + sql)) {
            resultSet.next();
            String type = resultSet.getString("type");
            if ("ALL".equalsIgnoreCase(type)) {
                return "ALL";
            }
            return "EXPLAIN type check";
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private int countCards() {
        return count("SELECT COUNT(*) FROM user_bank_card");
    }

    private int countPending() {
        return count("SELECT COUNT(*) FROM user_bank_card_replace WHERE pending_user_id IS NOT NULL");
    }

    private int count(String sql) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getInt(1);
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String readAccountCipher() {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement("SELECT account_cipher FROM user_bank_card");
                ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getString(1);
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private long readUserId() {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("SELECT user_id FROM user_bank_card")) {
            resultSet.next();
            return resultSet.getLong(1);
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @FunctionalInterface
    private interface IndexedStatusCall {
        int get(int index) throws Exception;
    }
}
