package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.boot.api.support.ControllableVerifyCodeSender;
import com.gameapi.boot.api.support.InMemoryVerifyCodeStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.service.UserLoginAccountStore;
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

/** Testcontainers MySQL 下的绑手机唯一键、条件更新与并发。 */
@SpringBootTest(
        properties = {
            "game.user.id-worker-id=7",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlPhoneBindStoreTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String PHONE = "2025550188";

    private static final String COUNTRY = "1";

    private static final String EMAIL = "mysql-bind@example.com";

    private static final String OTHER_EMAIL = "mysql-bind-2@example.com";

    private static final String AGREEMENT = "1.0.0";

    private static final String DEVICE = "device-mysql-bind";

    private static final String USER_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    private static final int CONCURRENT_THREADS = 8;

    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", USER_ISOLATION_CMD);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ControllableVerifyCodeSender sender;

    @Autowired
    private InMemoryVerifyCodeStore codeStore;

    @Autowired
    private UserLoginAccountStore loginAccountStore;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        applySql(Path.of("..", "sql", "mysql", "V1__user.sql"));
        applySql(Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applySql(Path.of("..", "sql", "mysql", "V9__user_login.sql"));
        applySql(Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
        registry.add("game.user-db.jdbc-url", MysqlPhoneBindStoreTest::userJdbcUrl);
        registry.add("game.user-db.username", USER_MYSQL::getUsername);
        registry.add("game.user-db.password", USER_MYSQL::getPassword);
    }

    @BeforeEach
    void resetState() throws Exception {
        sender.reset();
        codeStore.reset();
        clearUserRows();
    }

    @Test
    void bindWritesPhoneAndUsesUniqueIndex() throws Exception {
        String token = registerEmail(EMAIL);
        String verifyToken = issueBindToken(token, PHONE);
        mockMvc.perform(bind(token, PHONE, verifyToken)).andExpect(status().isOk());
        assertEquals(1, countPhone(COUNTRY, PHONE));
        long userId =
                loginAccountStore.findLoginByPhone(COUNTRY, PHONE).orElseThrow().getUserId();
        assertEquals(
                PHONE, loginAccountStore.findLoginById(userId).orElseThrow().getPhone());
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id, status, country_code, phone, email, register_method "
                        + "FROM user_account WHERE user_id = " + userId));
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id FROM user_account WHERE country_code = '1' AND phone = '2025550188'"));
        mockMvc.perform(bind(token, PHONE, verifyToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.PHONE_ALREADY_BOUND.name()));
    }

    @Test
    void occupiedPhoneKeepsFirstOwner() throws Exception {
        registerPhone();
        String token = registerEmail(EMAIL);
        String verifyToken = issueBindToken(token, PHONE);
        mockMvc.perform(bind(token, PHONE, verifyToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.PHONE_EXISTS.name()));
        assertEquals(1, countPhone(COUNTRY, PHONE));
    }

    @Test
    void concurrentBindSamePhoneKeepsOneOwner() throws Exception {
        String first = registerEmail(EMAIL);
        String second = registerEmail(OTHER_EMAIL);
        String firstToken = issueBindToken(first, PHONE);
        codeStore.reset();
        String secondToken = issueBindToken(second, PHONE);
        List<Integer> statuses = runConcurrent(index -> {
            String token = index % 2 == 0 ? first : second;
            String verifyToken = index % 2 == 0 ? firstToken : secondToken;
            return mockMvc.perform(bind(token, PHONE, verifyToken))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        });
        assertEquals(0, statuses.stream().filter(code -> code >= 500).count());
        assertEquals(1, countPhone(COUNTRY, PHONE));
        assertTrue(statuses.stream().anyMatch(code -> code == 200));
    }

    private String registerEmail(String email) throws Exception {
        String verifyToken = issueToken("EMAIL_REGISTER", email, null, null);
        MvcResult created = mockMvc.perform(client(post("/api/auth/register/email"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\""
                                + email
                                + "\",\"verifyToken\":\""
                                + verifyToken
                                + "\",\"agreementAccepted\":true,\"agreementVersion\":\""
                                + AGREEMENT
                                + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        codeStore.reset();
        return JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
    }

    private void registerPhone() throws Exception {
        String verifyToken = issueToken("PHONE_REGISTER", PHONE, COUNTRY, null);
        mockMvc.perform(client(post("/api/auth/register/phone"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\""
                                + PHONE
                                + "\",\"countryCode\":\""
                                + COUNTRY
                                + "\",\"verifyToken\":\""
                                + verifyToken
                                + "\",\"agreementAccepted\":true,\"agreementVersion\":\""
                                + AGREEMENT
                                + "\"}"))
                .andExpect(status().isOk());
        codeStore.reset();
    }

    private String issueBindToken(String userToken, String phone) throws Exception {
        return issueToken("PHONE_BIND", phone, COUNTRY, userToken);
    }

    private String issueToken(String scene, String target, String country, String userToken) throws Exception {
        MockHttpServletRequestBuilder send = client(post("/api/auth/code/send"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(sendJson(scene, target, country));
        if (userToken != null) {
            send = send.header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + userToken);
        }
        MvcResult sent = mockMvc.perform(send).andExpect(status().isOk()).andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        MvcResult verified = mockMvc.perform(client(post("/api/auth/code/verify"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifyJson(scene, target, country, sender.lastCode(), requestId)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(verified.getResponse().getContentAsString(), "$.data.verifyToken");
    }

    private MockHttpServletRequestBuilder bind(String token, String phone, String verifyToken) {
        return client(post("/api/auth/phone/bind"))
                .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\""
                        + phone
                        + "\",\"countryCode\":\""
                        + COUNTRY
                        + "\",\"verifyToken\":\""
                        + verifyToken
                        + "\"}");
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "h5")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, DEVICE);
    }

    private static String sendJson(String scene, String target, String country) {
        if (country == null) {
            return "{\"scene\":\"" + scene + "\",\"target\":\"" + target + "\"}";
        }
        return "{\"scene\":\"" + scene + "\",\"target\":\"" + target + "\",\"countryCode\":\"" + country + "\"}";
    }

    private static String verifyJson(String scene, String target, String country, String code, String requestId) {
        String countryField = country == null ? "" : ",\"countryCode\":\"" + country + "\"";
        return "{\"scene\":\""
                + scene
                + "\",\"target\":\""
                + target
                + "\""
                + countryField
                + ",\"code\":\""
                + code
                + "\",\"codeRequestId\":\""
                + requestId
                + "\"}";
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

    private int countPhone(String country, String phone) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM user_account WHERE country_code = ? AND phone = ?")) {
            statement.setString(1, country);
            statement.setString(2, phone);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @FunctionalInterface
    private interface IndexedStatusCall {
        int get(int index) throws Exception;
    }
}
