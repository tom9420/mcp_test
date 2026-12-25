package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.boot.api.support.ControllableOauthIdentityVerifier;
import com.gameapi.boot.api.support.ControllableVerifyCodeSender;
import com.gameapi.boot.api.support.InMemoryVerifyCodeStore;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.model.dto.DeviceLoginCommandDTO;
import com.gameapi.user.service.LoginStore;
import com.gameapi.user.service.PasswordHasher;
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
import java.sql.Timestamp;
import java.time.Instant;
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

/** Testcontainers MySQL 下的登录查找、绑定、锁定与设备写入。 */
@SpringBootTest(
        properties = {
            "game.user.id-worker-id=6",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlLoginStoreTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String PHONE = "2025550191";

    private static final String EMAIL = "mysql-login@example.com";

    private static final String COUNTRY = "1";

    private static final String AGREEMENT = "1.0.0";

    private static final String PASSWORD = "Secret123";

    private static final String DEVICE = "device-mysql-login";

    private static final String USER_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    private static final int CONCURRENT_THREADS = 8;

    private static final int LOCK_COUNT = 5;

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
    private ControllableOauthIdentityVerifier oauthVerifier;

    @Autowired
    private UserLoginAccountStore loginAccountStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private LoginStore loginStore;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        applySql(Path.of("..", "sql", "mysql", "V1__user.sql"));
        applySql(Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applySql(Path.of("..", "sql", "mysql", "V9__user_login.sql"));
        applySql(Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
        registry.add("game.user-db.jdbc-url", MysqlLoginStoreTest::userJdbcUrl);
        registry.add("game.user-db.username", USER_MYSQL::getUsername);
        registry.add("game.user-db.password", USER_MYSQL::getPassword);
    }

    @BeforeEach
    void resetCodeState() throws Exception {
        sender.reset();
        codeStore.reset();
        oauthVerifier.reset();
        clearUserRows();
    }

    @Test
    void phoneLoginReadsRegisterIdentityAndWritesDevice() throws Exception {
        registerPhone();
        String verifyToken = issueToken("PHONE_LOGIN", PHONE, COUNTRY);
        MvcResult logged = mockMvc.perform(phoneLogin(verifyToken))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(logged.getResponse().getContentAsString(), "$.data.userInfo.userId");
        assertEquals(1, countPhone(COUNTRY, PHONE));
        assertEquals(1, countDevice(userId.longValue(), DEVICE));
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id, status, country_code, phone, email FROM user_account "
                        + "WHERE country_code = '1' AND phone = '2025550191'"));
    }

    @Test
    void oauthBindingUniqueAndDoesNotWriteOccupiedEmail() throws Exception {
        registerEmail();
        oauthVerifier.setProviderUserId("mysql-google-1");
        oauthVerifier.setEmail(EMAIL);
        MvcResult created =
                mockMvc.perform(oauthLogin()).andExpect(status().isOk()).andReturn();
        Number oauthUserId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userInfo.userId");
        mockMvc.perform(oauthLogin()).andExpect(status().isOk());
        assertEquals(1, countOauth("GOOGLE", "mysql-google-1"));
        assertEquals(1, countEmail(EMAIL));
        assertTrue(loginAccountStore.findLoginByEmail(EMAIL).isPresent());
        assertEquals(0, countCredential(oauthUserId.longValue()));
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id FROM user_oauth_binding WHERE provider = 'GOOGLE' "
                        + "AND provider_user_id = 'mysql-google-1'"));
    }

    @Test
    void passwordLockRowUpdatesOnPrimaryKey() throws Exception {
        long userId = registerEmail();
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        mockMvc.perform(emailPassword("Wrong123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_INVALID.name()));
        assertEquals(1, countLock(userId));
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id, fail_count FROM user_password_lock WHERE user_id = " + userId));
        assertEquals("READ-COMMITTED", isolation());
    }

    @Test
    void successfulPasswordLoginClearsLockedUntil() throws Exception {
        long userId = registerEmail();
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        for (int i = 0; i < LOCK_COUNT; i++) {
            mockMvc.perform(emailPassword("Wrong123")).andExpect(status().isBadRequest());
        }
        expireLock(userId);
        mockMvc.perform(emailPassword(PASSWORD)).andExpect(status().isOk());
        assertEquals(1, countLock(userId));
        assertTrue(lockedUntilIsNull(userId));
        assertEquals(0, failCount(userId));
    }

    @Test
    void concurrentOauthFirstLoginCreatesOneAccount() throws Exception {
        oauthVerifier.setProviderUserId("mysql-google-race");
        List<Integer> statuses = runConcurrent(
                () -> mockMvc.perform(oauthLogin()).andReturn().getResponse().getStatus());
        assertEquals(
                CONCURRENT_THREADS,
                statuses.stream().filter(code -> code == 200).count());
        assertEquals(1, countOauth("GOOGLE", "mysql-google-race"));
        assertEquals(1, countAccounts());
    }

    @Test
    void concurrentDeviceUpsertKeepsOneRow() throws Exception {
        registerPhone();
        long userId =
                loginAccountStore.findLoginByPhone(COUNTRY, PHONE).orElseThrow().getUserId();
        List<Integer> statuses = runConcurrent(() -> {
            loginStore.upsertDevice(DeviceLoginCommandDTO.builder()
                    .userId(userId)
                    .deviceId(DEVICE)
                    .platform("h5")
                    .build());
            return 200;
        });
        assertEquals(
                CONCURRENT_THREADS,
                statuses.stream().filter(code -> code == 200).count());
        assertEquals(1, countDevice(userId, DEVICE));
    }

    @Test
    void concurrentPasswordLockFirstWriteKeepsOneRow() throws Exception {
        long userId = registerEmail();
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        List<Integer> statuses = runConcurrent(() -> mockMvc.perform(emailPassword("Wrong123"))
                .andReturn()
                .getResponse()
                .getStatus());
        assertEquals(0, statuses.stream().filter(code -> code >= 500).count());
        assertEquals(1, countLock(userId));
    }

    private void registerPhone() throws Exception {
        String verifyToken = issueToken("PHONE_REGISTER", PHONE, COUNTRY);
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

    private long registerEmail() throws Exception {
        String verifyToken = issueToken("EMAIL_REGISTER", EMAIL, null);
        MvcResult created = mockMvc.perform(client(post("/api/auth/register/email"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\""
                                + EMAIL
                                + "\",\"verifyToken\":\""
                                + verifyToken
                                + "\",\"agreementAccepted\":true,\"agreementVersion\":\""
                                + AGREEMENT
                                + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        codeStore.reset();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        return userId.longValue();
    }

    private String issueToken(String scene, String target, String country) throws Exception {
        MvcResult sent = mockMvc.perform(client(post("/api/auth/code/send"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sendJson(scene, target, country)))
                .andExpect(status().isOk())
                .andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        MvcResult verified = mockMvc.perform(client(post("/api/auth/code/verify"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifyJson(scene, target, country, sender.lastCode(), requestId)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(verified.getResponse().getContentAsString(), "$.data.verifyToken");
    }

    private MockHttpServletRequestBuilder phoneLogin(String verifyToken) {
        return client(post("/api/auth/login/phone"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\""
                        + PHONE
                        + "\",\"countryCode\":\""
                        + COUNTRY
                        + "\",\"verifyToken\":\""
                        + verifyToken
                        + "\"}");
    }

    private MockHttpServletRequestBuilder oauthLogin() {
        return client(post("/api/auth/oauth/login"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"provider\":\"GOOGLE\",\"token\":\"mysql-token\"}");
    }

    private MockHttpServletRequestBuilder emailPassword(String password) {
        return client(post("/api/auth/login/email/password"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + EMAIL + "\",\"password\":\"" + password + "\"}");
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

    private List<Integer> runConcurrent(StatusCall call) throws Exception {
        return runConcurrentIndexed(index -> call.get());
    }

    private List<Integer> runConcurrentIndexed(IndexedStatusCall call) throws Exception {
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

    private void expireLock(long userId) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(
                        "UPDATE user_password_lock SET locked_until = ? WHERE user_id = ?")) {
            statement.setTimestamp(1, Timestamp.from(Instant.now().minusSeconds(60)));
            statement.setLong(2, userId);
            statement.executeUpdate();
        }
    }

    private boolean lockedUntilIsNull(long userId) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement =
                        connection.prepareStatement("SELECT locked_until FROM user_password_lock WHERE user_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getTimestamp(1) == null;
            }
        }
    }

    private int failCount(long userId) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement =
                        connection.prepareStatement("SELECT fail_count FROM user_password_lock WHERE user_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private String isolation() throws Exception {
        try (Connection connection =
                        DriverManager.getConnection(userJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("SELECT @@transaction_isolation")) {
            resultSet.next();
            return resultSet.getString(1);
        }
    }

    private int countAccounts() {
        return count("SELECT COUNT(*) FROM user_account WHERE register_method = ?", "OAUTH");
    }

    @FunctionalInterface
    private interface StatusCall {
        int get() throws Exception;
    }

    @FunctionalInterface
    private interface IndexedStatusCall {
        int get(int index) throws Exception;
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
        return count("SELECT COUNT(*) FROM user_account WHERE country_code = ? AND phone = ?", country, phone);
    }

    private int countEmail(String email) {
        return count("SELECT COUNT(*) FROM user_account WHERE email = ?", email);
    }

    private int countOauth(String provider, String providerUserId) {
        return count(
                "SELECT COUNT(*) FROM user_oauth_binding WHERE provider = ? AND provider_user_id = ?",
                provider,
                providerUserId);
    }

    private int countDevice(long userId, String deviceId) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM user_device WHERE user_id = ? AND device_id = ?")) {
            statement.setLong(1, userId);
            statement.setString(2, deviceId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private int countLock(long userId) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement =
                        connection.prepareStatement("SELECT COUNT(*) FROM user_password_lock WHERE user_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private int countCredential(long userId) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement =
                        connection.prepareStatement("SELECT COUNT(*) FROM user_credential WHERE user_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private int count(String sql, String first, String second) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, first);
            statement.setString(2, second);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private int count(String sql, String first) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, first);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
