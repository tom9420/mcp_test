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

/** Testcontainers MySQL 下的设密写入与清锁回读。 */
@SpringBootTest(
        properties = {
            "game.user.id-worker-id=8",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlPasswordStoreTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String EMAIL = "mysql-password@example.com";

    private static final String AGREEMENT = "1.0.0";

    private static final String PASSWORD = "Secret123";

    private static final String NEW_PASSWORD = "NextPass9";

    private static final String DEVICE = "device-mysql-password";

    private static final String USER_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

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
    private UserLoginAccountStore loginAccountStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        applySql(Path.of("..", "sql", "mysql", "V1__user.sql"));
        applySql(Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applySql(Path.of("..", "sql", "mysql", "V9__user_login.sql"));
        applySql(Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
        registry.add("game.user-db.jdbc-url", MysqlPasswordStoreTest::userJdbcUrl);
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
    void profileSetWritesCredentialAndPasswordLoginWorks() throws Exception {
        String token = registerEmail();
        long userId = loginAccountStore.findLoginByEmail(EMAIL).orElseThrow().getUserId();
        assertEquals(0, countCredential(userId));
        sendSetCode(token);
        mockMvc.perform(profileSet(token, sender.lastCode(), PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordSet").value(true));
        assertEquals(1, countCredential(userId));
        assertTrue(passwordHasher.isSlowHash(readHash(userId)));
        mockMvc.perform(emailPassword(PASSWORD)).andExpect(status().isOk());
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id, password_hash FROM user_credential WHERE user_id = " + userId));
    }

    @Test
    void resetClearsLockedUntil() throws Exception {
        String token = registerEmail();
        long userId = loginAccountStore.findLoginByEmail(EMAIL).orElseThrow().getUserId();
        sendSetCode(token);
        mockMvc.perform(profileSet(token, sender.lastCode(), PASSWORD)).andExpect(status().isOk());
        codeStore.reset();
        for (int i = 0; i < LOCK_COUNT; i++) {
            mockMvc.perform(emailPassword("Wrong123")).andExpect(status().isBadRequest());
        }
        mockMvc.perform(emailPassword(PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_LOCKED.name()));
        String verifyToken = issueToken("EMAIL_PASSWORD_RESET", null);
        mockMvc.perform(authReset(verifyToken, NEW_PASSWORD)).andExpect(status().isOk());
        assertEquals(1, countLock(userId));
        assertTrue(lockedUntilIsNull(userId));
        assertEquals(0, failCount(userId));
        mockMvc.perform(emailPassword(NEW_PASSWORD)).andExpect(status().isOk());
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex(
                        "SELECT user_id, fail_count, locked_until FROM user_password_lock WHERE user_id = " + userId));
    }

    @Test
    void overwriteCredentialOnPasswordChange() throws Exception {
        String token = registerEmail();
        long userId = loginAccountStore.findLoginByEmail(EMAIL).orElseThrow().getUserId();
        sendSetCode(token);
        mockMvc.perform(profileSet(token, sender.lastCode(), PASSWORD)).andExpect(status().isOk());
        codeStore.reset();
        sendSetCode(token);
        mockMvc.perform(profileSet(token, sender.lastCode(), NEW_PASSWORD)).andExpect(status().isOk());
        assertEquals(1, countCredential(userId));
        mockMvc.perform(emailPassword(NEW_PASSWORD)).andExpect(status().isOk());
        mockMvc.perform(emailPassword(PASSWORD)).andExpect(status().isBadRequest());
    }

    private String registerEmail() throws Exception {
        String verifyToken = issueToken("EMAIL_REGISTER", null);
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
        return JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
    }

    private void sendSetCode(String token) throws Exception {
        mockMvc.perform(sendBuilder("EMAIL_PASSWORD_SET", token)).andExpect(status().isOk());
    }

    private String issueToken(String scene, String bearer) throws Exception {
        MvcResult sent = mockMvc.perform(sendBuilder(scene, bearer))
                .andExpect(status().isOk())
                .andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        MvcResult verified = mockMvc.perform(client(post("/api/auth/code/verify"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scene\":\""
                                + scene
                                + "\",\"target\":\""
                                + EMAIL
                                + "\",\"code\":\""
                                + sender.lastCode()
                                + "\",\"codeRequestId\":\""
                                + requestId
                                + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(verified.getResponse().getContentAsString(), "$.data.verifyToken");
    }

    private MockHttpServletRequestBuilder sendBuilder(String scene, String bearer) {
        MockHttpServletRequestBuilder builder = client(post("/api/auth/code/send"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"scene\":\"" + scene + "\",\"target\":\"" + EMAIL + "\"}");
        if (bearer != null) {
            builder.header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + bearer);
        }
        return builder;
    }

    private MockHttpServletRequestBuilder profileSet(String token, String code, String password) {
        return client(post("/api/user/security/password/set"))
                .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"emailCode\":\""
                        + code
                        + "\",\"newPassword\":\""
                        + password
                        + "\",\"confirmPassword\":\""
                        + password
                        + "\"}");
    }

    private MockHttpServletRequestBuilder authReset(String verifyToken, String password) {
        return client(post("/api/auth/password/email/set"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\""
                        + EMAIL
                        + "\",\"verifyToken\":\""
                        + verifyToken
                        + "\",\"newPassword\":\""
                        + password
                        + "\",\"confirmPassword\":\""
                        + password
                        + "\",\"source\":\"reset\"}");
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

    private static String userJdbcUrl() {
        String url = USER_MYSQL.getJdbcUrl();
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + "sessionVariables=transaction_isolation='READ-COMMITTED'";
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

    private String readHash(long userId) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement =
                        connection.prepareStatement("SELECT password_hash FROM user_credential WHERE user_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getString(1);
            }
        }
    }

    private int countCredential(long userId) {
        return count("SELECT COUNT(*) FROM user_credential WHERE user_id = ?", userId);
    }

    private int countLock(long userId) {
        return count("SELECT COUNT(*) FROM user_password_lock WHERE user_id = ?", userId);
    }

    private int count(String sql, long userId) {
        try (Connection connection = DriverManager.getConnection(
                        USER_MYSQL.getJdbcUrl(), USER_MYSQL.getUsername(), USER_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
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
}
