package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.boot.api.support.ControllableOauthIdentityVerifier;
import com.gameapi.boot.api.support.ControllableVerifyCodeSender;
import com.gameapi.boot.api.support.InMemoryVerifyCodeStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.shard.routing.LogicalShard;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.UserLoginAccountStore;
import com.gameapi.user.service.UserProfileQueryStore;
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

/** Testcontainers MySQL 下的个人中心只读查询。 */
@SpringBootTest(
        properties = {
            "game.wallet.store=mysql",
            "game.user.id-worker-id=9",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlProfileStoreTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String PHONE = "2025550166";

    private static final String EMAIL = "mysql-profile@example.com";

    private static final String COUNTRY = "1";

    private static final String AGREEMENT = "1.0.0";

    private static final String PASSWORD = "Secret123";

    private static final String DEVICE = "device-mysql-profile";

    private static final String USER_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    private static final String WALLET_ISOLATION_CMD = "--transaction-isolation=READ-COMMITTED";

    private static final int PRIMARY0_SHARD_END = 32;

    private static final int LOGICAL_SHARD_COUNT = 64;

    private static final int OPEN_ACCOUNT_ROWS = 2;

    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
            .withUsername("game")
            .withPassword("test-mysql-secret")
            .withCommand("mysqld", USER_ISOLATION_CMD);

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
    private ControllableVerifyCodeSender sender;

    @Autowired
    private InMemoryVerifyCodeStore codeStore;

    @Autowired
    private ControllableOauthIdentityVerifier oauthVerifier;

    @Autowired
    private UserLoginAccountStore loginAccountStore;

    @Autowired
    private UserProfileQueryStore profileQueryStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        initSchemas();
        registry.add("game.user-db.jdbc-url", USER_MYSQL::getJdbcUrl);
        registry.add("game.user-db.username", USER_MYSQL::getUsername);
        registry.add("game.user-db.password", USER_MYSQL::getPassword);
        registry.add("game.wallet.primary0.jdbc-url", () -> walletUrl(WALLET0_MYSQL));
        registry.add("game.wallet.primary0.username", WALLET0_MYSQL::getUsername);
        registry.add("game.wallet.primary0.password", WALLET0_MYSQL::getPassword);
        registry.add("game.wallet.primary1.jdbc-url", () -> walletUrl(WALLET1_MYSQL));
        registry.add("game.wallet.primary1.username", WALLET1_MYSQL::getUsername);
        registry.add("game.wallet.primary1.password", WALLET1_MYSQL::getPassword);
    }

    @BeforeEach
    void resetCodeState() throws Exception {
        sender.reset();
        codeStore.reset();
        oauthVerifier.reset();
        clearUserRows();
    }

    @Test
    void phoneSummaryReadsMaskedIdentityAndAvailableBalance() throws Exception {
        String token = registerPhone();
        long userId =
                loginAccountStore.findLoginByPhone(COUNTRY, PHONE).orElseThrow().getUserId();
        mockMvc.perform(authed(get("/api/user/profile/summary"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registerMethod").value("PHONE"))
                .andExpect(jsonPath("$.data.phoneMasked").value("****0166"))
                .andExpect(jsonPath("$.data.gcBalance").value("0"))
                .andExpect(jsonPath("$.data.lockedScBalance").doesNotExist());
        assertEquals(PHONE, profileQueryStore.findByUserId(userId).orElseThrow().getPhone());
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id, register_method, country_code, phone, email, status "
                        + "FROM user_account WHERE user_id = "
                        + userId));
        assertWalletRow(userId);
    }

    @Test
    void credentialTimestampIsReadWithoutSelectingHash() throws Exception {
        long userId = registerEmail();
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        String token = loginEmail();
        mockMvc.perform(authed(get("/api/user/security/status"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andExpect(jsonPath("$.data.emailMasked").value("m****@example.com"));
        assertFalse(profileQueryStore.findByUserId(userId).orElseThrow().getPasswordUpdatedAt() == null);
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id, updated_at FROM user_credential WHERE user_id = " + userId));
    }

    @Test
    void oauthProvidersAreListedByUserId() throws Exception {
        oauthVerifier.setProviderUserId("mysql-profile-google");
        MvcResult created =
                mockMvc.perform(oauthLogin()).andExpect(status().isOk()).andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userInfo.userId");
        String token = JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
        openWallet(userId.longValue());
        mockMvc.perform(authed(get("/api/user/security/status"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registerMethod").value("OAUTH"))
                .andExpect(jsonPath("$.data.boundMethod[0]").value("GOOGLE"));
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT provider FROM user_oauth_binding WHERE user_id = " + userId.longValue()));
        assertEquals(
                "EXPLAIN type check",
                explainUsesIndex("SELECT user_id, nickname, avatar_url FROM user_profile WHERE user_id = " + userId));
    }

    private String registerPhone() throws Exception {
        String verifyToken = issueToken("PHONE_REGISTER", PHONE, COUNTRY);
        MvcResult created = mockMvc.perform(client(post("/api/auth/register/phone"))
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
                .andExpect(status().isOk())
                .andReturn();
        codeStore.reset();
        return JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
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

    private String loginEmail() throws Exception {
        String verifyToken = issueToken("EMAIL_LOGIN", EMAIL, null);
        MvcResult logged = mockMvc.perform(client(post("/api/auth/login/email/code"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"verifyToken\":\"" + verifyToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(logged.getResponse().getContentAsString(), "$.data.token");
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

    private void openWallet(long userId) throws Exception {
        mockMvc.perform(post("/internal/wallet/open")
                        .header(AuthHeaders.INTERNAL_TOKEN, "test-internal-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder oauthLogin() {
        return client(post("/api/auth/oauth/login"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"provider\":\"GOOGLE\",\"token\":\"mysql-profile-token\"}");
    }

    private void assertWalletRow(long userId) throws SQLException {
        int shard = LogicalShard.indexOf(userId);
        MySQLContainer container = shard < PRIMARY0_SHARD_END ? WALLET0_MYSQL : WALLET1_MYSQL;
        String database = String.format("wallet_%02d", shard);
        String jdbcUrl = walletUrl(container);
        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, container.getUsername(), container.getPassword());
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM " + database + ".wallet_account WHERE user_id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                assertEquals(OPEN_ACCOUNT_ROWS, resultSet.getInt(1));
            }
        }
    }

    private static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder builder, String token) {
        return client(builder).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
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

    private static void initSchemas() throws Exception {
        applyUserSql(Path.of("..", "sql", "mysql", "V1__user.sql"));
        applyUserSql(Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applyUserSql(Path.of("..", "sql", "mysql", "V9__user_login.sql"));
        applyUserSql(Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
        executeAsRoot(WALLET0_MYSQL, "CREATE DATABASE IF NOT EXISTS wallet_00");
        executeAsRoot(WALLET1_MYSQL, "CREATE DATABASE IF NOT EXISTS wallet_32");
        executeAsRoot(WALLET0_MYSQL, "GRANT ALL ON wallet_00.* TO 'game'@'%'");
        executeAsRoot(WALLET1_MYSQL, "GRANT ALL ON wallet_32.* TO 'game'@'%'");
        applyWalletSql(WALLET0_MYSQL, "wallet_00", Path.of("..", "sql", "mysql", "V3__wallet_logical.sql"));
        applyWalletSql(WALLET0_MYSQL, "wallet_00", Path.of("..", "sql", "mysql", "V4__wallet_preference.sql"));
        applyWalletSql(WALLET1_MYSQL, "wallet_32", Path.of("..", "sql", "mysql", "V3__wallet_logical.sql"));
        applyWalletSql(WALLET1_MYSQL, "wallet_32", Path.of("..", "sql", "mysql", "V4__wallet_preference.sql"));
        createRemainingWalletSchemas();
    }

    private static void createRemainingWalletSchemas() throws Exception {
        for (int shard = 1; shard < PRIMARY0_SHARD_END; shard++) {
            createWalletSchema(WALLET0_MYSQL, shard);
        }
        for (int shard = PRIMARY0_SHARD_END + 1; shard < LOGICAL_SHARD_COUNT; shard++) {
            createWalletSchema(WALLET1_MYSQL, shard);
        }
    }

    private static void createWalletSchema(MySQLContainer container, int shard) throws Exception {
        String database = String.format("wallet_%02d", shard);
        executeAsRoot(container, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
        executeAsRoot(container, "GRANT ALL ON `" + database + "`.* TO 'game'@'%'");
        applyWalletSql(container, database, Path.of("..", "sql", "mysql", "V3__wallet_logical.sql"));
        applyWalletSql(container, database, Path.of("..", "sql", "mysql", "V4__wallet_preference.sql"));
    }

    private static String walletUrl(MySQLContainer container) {
        return "jdbc:mysql://"
                + container.getHost()
                + ":"
                + container.getMappedPort(MySQLContainer.MYSQL_PORT)
                + "/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"
                + "&sessionVariables=transaction_isolation='READ-COMMITTED'";
    }

    private static void applyUserSql(Path sqlFile) throws Exception {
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

    private static void applyWalletSql(MySQLContainer container, String database, Path sqlFile) throws Exception {
        String sql = Files.readString(sqlFile);
        try (Connection connection =
                        DriverManager.getConnection(walletUrl(container), MYSQL_ROOT, container.getPassword());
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
                        DriverManager.getConnection(walletUrl(container), MYSQL_ROOT, container.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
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
            statement.execute("DELETE FROM user_restriction");
            statement.execute("DELETE FROM user_account");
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
}
