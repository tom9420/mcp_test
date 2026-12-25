package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.support.AuthConfigSelectCounter;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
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

/** Testcontainers MySQL 下的登录注册配置持久化验收。 */
@SpringBootTest(
        properties = {
            "game.user.id-worker-id=6",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token",
            "game.admin.jwt-secret=test-only-admin-jwt-secret-not-for-prod",
            "game.admin.bootstrap-username=admin",
            "game.admin.bootstrap-password=AdminPass1"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlAuthConfigStoreTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final int PUBLISHED_COOLDOWN = 75;

    private static final int REASON_OVER_LIMIT = 256;

    private static final int SINGLE_BATCH_SELECT = 1;

    private static final int CACHED_READ_SELECT = 0;

    private static final String TRUE_TEXT = "true";

    private static final String FALSE_TEXT = "false";

    @Container
    private static final MySQLContainer ADMIN_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("config_db")
            .withUsername("game")
            .withPassword("test-mysql-secret");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthConfigService authConfigService;

    @Autowired
    @Qualifier("adminSqlSessionFactory")
    private SqlSessionFactory adminSqlSessionFactory;

    private final AuthConfigSelectCounter selectCounter = new AuthConfigSelectCounter();

    private boolean interceptorAdded;

    @BeforeEach
    void attachSelectCounter() {
        if (!interceptorAdded) {
            adminSqlSessionFactory.getConfiguration().addInterceptor(selectCounter);
            interceptorAdded = true;
        }
        selectCounter.reset();
    }

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        initSchema();
        registry.add("game.admin-db.jdbc-url", ADMIN_MYSQL::getJdbcUrl);
        registry.add("game.admin-db.username", ADMIN_MYSQL::getUsername);
        registry.add("game.admin-db.password", ADMIN_MYSQL::getPassword);
    }

    @Test
    void publishPersistsValueVersionAndAudit() throws Exception {
        String token = login();
        int beforeVersion = Integer.parseInt(readValue("auth.meta.configVersion"));
        mockMvc.perform(post("/admin/auth/config/save")
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"emailCooldownSeconds\",\"value\":\"75\","
                                + "\"reason\":\"mysql-config\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configVersion").value(beforeVersion + 1));
        mockMvc.perform(get("/api/auth/config")
                        .header(ClientHeaders.PLATFORM, ClientHeaders.PLATFORM_IOS)
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, "device-mysql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.limits.email.cooldownSeconds").value(PUBLISHED_COOLDOWN));
        assertEquals("75", readValue("emailCooldownSeconds"));
        assertEquals(1, countAudit("mysql-config"));
        assertTrue(readAuditBefore("mysql-config").contains("emailCooldownSeconds=60"));
        assertTrue(readAuditAfter("mysql-config").contains("emailCooldownSeconds=75"));
    }

    @Test
    void concurrentRegisterCloseKeepsOneMethodAndVersion() throws Exception {
        String token = login();
        restoreRegisterSwitches(token);
        int beforeVersion = Integer.parseInt(readValue("auth.meta.configVersion"));
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        Thread phoneCloser = closer(token, "phoneRegister", "close-phone-register", start, accepted);
        Thread emailCloser = closer(token, "emailRegister", "close-email-register", start, accepted);
        phoneCloser.start();
        emailCloser.start();
        start.countDown();
        phoneCloser.join();
        emailCloser.join();
        boolean phoneOn = TRUE_TEXT.equals(readValue("phoneRegister"));
        boolean emailOn = TRUE_TEXT.equals(readValue("emailRegister"));
        assertTrue(phoneOn || emailOn);
        assertFalse(phoneOn && emailOn);
        assertEquals(1, accepted.get());
        assertEquals(beforeVersion + 1, Integer.parseInt(readValue("auth.meta.configVersion")));
        restoreRegisterSwitches(token);
    }

    @Test
    void overlongReasonRejectsWithoutWrite() throws Exception {
        String token = login();
        String beforeCooldown = readValue("emailCooldownSeconds");
        String beforeVersion = readValue("auth.meta.configVersion");
        int beforeAudit = countAllAudit();
        String overlong = "r".repeat(REASON_OVER_LIMIT);
        mockMvc.perform(post("/admin/auth/config/save")
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"emailCooldownSeconds\",\"value\":\"88\",\"reason\":\""
                                + overlong
                                + "\"}"))
                .andExpect(status().isBadRequest());
        assertEquals(beforeCooldown, readValue("emailCooldownSeconds"));
        assertEquals(beforeVersion, readValue("auth.meta.configVersion"));
        assertEquals(beforeAudit, countAllAudit());
    }

    @Test
    void clientReadUsesSingleBatchSelect() throws Exception {
        authConfigService.invalidatePublishedCache();
        selectCounter.reset();
        mockMvc.perform(get("/api/auth/config")
                        .header(ClientHeaders.PLATFORM, ClientHeaders.PLATFORM_IOS)
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, "device-mysql"))
                .andExpect(status().isOk());
        assertEquals(SINGLE_BATCH_SELECT, selectCounter.count());
        selectCounter.reset();
        mockMvc.perform(get("/api/auth/config")
                        .header(ClientHeaders.PLATFORM, ClientHeaders.PLATFORM_IOS)
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, "device-mysql"))
                .andExpect(status().isOk());
        assertEquals(CACHED_READ_SELECT, selectCounter.count());
    }

    @Test
    void configLookupUsesPrimaryKey() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        ADMIN_MYSQL.getJdbcUrl(), ADMIN_MYSQL.getUsername(), ADMIN_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(
                        "EXPLAIN SELECT config_key, config_value, value_type, readonly_flag, config_version"
                                + " FROM auth_config WHERE config_key = ?")) {
            statement.setString(1, "agreementVersion");
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                String key = resultSet.getString("key");
                String type = resultSet.getString("type");
                assertEquals("PRIMARY", key);
                assertTrue(!"ALL".equalsIgnoreCase(type));
            }
        }
    }

    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"admin\",\"password\":\"AdminPass1\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private static void initSchema() throws Exception {
        applySql(Path.of("..", "sql", "mysql", "V6__admin.sql"));
        applySql(Path.of("..", "sql", "mysql", "V7__auth_config.sql"));
        applySql(Path.of("..", "sql", "mysql", "V12__admin_user_permissions.sql"));
        applySql(Path.of("..", "sql", "mysql", "V13__wallet_admin.sql"));
    }

    private static void applySql(Path sqlFile) throws Exception {
        String sql = Files.readString(sqlFile);
        try (Connection connection =
                        DriverManager.getConnection(ADMIN_MYSQL.getJdbcUrl(), MYSQL_ROOT, ADMIN_MYSQL.getPassword());
                Statement statement = connection.createStatement()) {
            for (String part : sql.split(";")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    statement.execute(trimmed);
                }
            }
        }
    }

    private Thread closer(String token, String configKey, String reason, CountDownLatch start, AtomicInteger accepted) {
        return new Thread(() -> {
            try {
                start.await();
                int status = mockMvc.perform(post("/admin/auth/config/save")
                                .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"configKey\":\"" + configKey + "\",\"value\":\"false\",\"reason\":\""
                                        + reason
                                        + "\"}"))
                        .andReturn()
                        .getResponse()
                        .getStatus();
                if (status == 200) {
                    accepted.incrementAndGet();
                }
            } catch (Exception ex) {
                throw new IllegalStateException(ex);
            }
        });
    }

    private void restoreRegisterSwitches(String token) throws Exception {
        if (FALSE_TEXT.equals(readValue("phoneRegister"))) {
            publish(token, "phoneRegister", TRUE_TEXT, "restore-phone-register");
        }
        if (FALSE_TEXT.equals(readValue("emailRegister"))) {
            publish(token, "emailRegister", TRUE_TEXT, "restore-email-register");
        }
    }

    private void publish(String token, String configKey, String value, String reason) throws Exception {
        mockMvc.perform(post("/admin/auth/config/save")
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"" + configKey + "\",\"value\":\"" + value + "\",\"reason\":\""
                                + reason
                                + "\"}"))
                .andExpect(status().isOk());
    }

    private int countAllAudit() {
        return Integer.parseInt(queryStatus("SELECT COUNT(*) FROM admin_audit_log"));
    }

    private String queryStatus(String sql) {
        try (Connection connection = DriverManager.getConnection(
                        ADMIN_MYSQL.getJdbcUrl(), ADMIN_MYSQL.getUsername(), ADMIN_MYSQL.getPassword());
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getString(1);
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String readValue(String configKey) {
        return queryString("SELECT config_value FROM auth_config WHERE config_key = ?", configKey);
    }

    private int countAudit(String reason) {
        return Integer.parseInt(queryString("SELECT COUNT(*) FROM admin_audit_log WHERE reason = ?", reason));
    }

    private String readAuditBefore(String reason) {
        return queryString("SELECT before_value FROM admin_audit_log WHERE reason = ?", reason);
    }

    private String readAuditAfter(String reason) {
        return queryString("SELECT after_value FROM admin_audit_log WHERE reason = ?", reason);
    }

    private String queryString(String sql, String value) {
        try (Connection connection = DriverManager.getConnection(
                        ADMIN_MYSQL.getJdbcUrl(), ADMIN_MYSQL.getUsername(), ADMIN_MYSQL.getPassword());
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getString(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
