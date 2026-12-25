package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.boot.api.support.ControllableVerifyCodeSender;
import com.gameapi.boot.api.support.InMemoryVerifyCodeStore;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.service.UserStore;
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

/** Testcontainers MySQL 下的公开注册唯一键与无凭证写入。 */
@SpringBootTest(
        properties = {
            "game.user.id-worker-id=5",
            "game.auth.token-secret=test-only-hmac-secret-not-for-prod",
            "game.internal.token=test-internal-token"
        })
@AutoConfigureMockMvc
@Testcontainers
class MysqlRegisterStoreTest {

    private static final String MYSQL_IMAGE = "mysql:8.0";

    private static final String MYSQL_ROOT = "root";

    private static final String PHONE = "2025550188";

    private static final String EMAIL = "mysql-register@example.com";

    private static final String COUNTRY = "1";

    private static final String AGREEMENT = "1.0.0";

    @Container
    private static final MySQLContainer USER_MYSQL = new MySQLContainer(MYSQL_IMAGE)
            .withDatabaseName("user_db")
            .withUsername("game")
            .withPassword("test-mysql-secret");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ControllableVerifyCodeSender sender;

    @Autowired
    private InMemoryVerifyCodeStore codeStore;

    @Autowired
    private UserStore userStore;

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) throws Exception {
        applySql(Path.of("..", "sql", "mysql", "V1__user.sql"));
        applySql(Path.of("..", "sql", "mysql", "V8__user_register_identity.sql"));
        applySql(Path.of("..", "sql", "mysql", "V11__user_restriction.sql"));
        registry.add("game.user-db.jdbc-url", USER_MYSQL::getJdbcUrl);
        registry.add("game.user-db.username", USER_MYSQL::getUsername);
        registry.add("game.user-db.password", USER_MYSQL::getPassword);
    }

    @BeforeEach
    void resetCodeState() {
        sender.reset();
        codeStore.reset();
    }

    @Test
    void phoneRegisterWritesIdentityWithoutCredential() throws Exception {
        String verifyToken = issueToken("PHONE_REGISTER", PHONE, COUNTRY);
        MvcResult created = mockMvc.perform(phoneRegister(PHONE, verifyToken))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        assertTrue(userStore.findPasswordHash(userId.longValue()).isEmpty());
        assertEquals(1, countPhone(COUNTRY, PHONE));
        assertEquals(0, countCredential(userId.longValue()));
        codeStore.reset();
        String second = issueToken("PHONE_REGISTER", PHONE, COUNTRY);
        mockMvc.perform(phoneRegister(PHONE, second))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.PHONE_EXISTS.name()));
        assertEquals(1, countPhone(COUNTRY, PHONE));
    }

    @Test
    void emailRegisterWritesIdentityWithoutCredential() throws Exception {
        String verifyToken = issueToken("EMAIL_REGISTER", EMAIL, null);
        MvcResult created = mockMvc.perform(emailRegister(EMAIL, verifyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordSet").value(false))
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        assertEquals(1, countEmail(EMAIL));
        assertEquals(0, countCredential(userId.longValue()));
        codeStore.reset();
        String second = issueToken("EMAIL_REGISTER", EMAIL, null);
        mockMvc.perform(emailRegister(EMAIL, second))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.EMAIL_EXISTS.name()));
        assertEquals(1, countEmail(EMAIL));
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

    private MockHttpServletRequestBuilder phoneRegister(String phone, String verifyToken) {
        return client(post("/api/auth/register/phone"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\""
                        + phone
                        + "\",\"countryCode\":\""
                        + COUNTRY
                        + "\",\"verifyToken\":\""
                        + verifyToken
                        + "\",\"agreementAccepted\":true,\"agreementVersion\":\""
                        + AGREEMENT
                        + "\"}");
    }

    private MockHttpServletRequestBuilder emailRegister(String email, String verifyToken) {
        return client(post("/api/auth/register/email"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\""
                        + email
                        + "\",\"verifyToken\":\""
                        + verifyToken
                        + "\",\"agreementAccepted\":true,\"agreementVersion\":\""
                        + AGREEMENT
                        + "\"}");
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "h5")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, "device-mysql-register");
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

    private int countPhone(String country, String phone) {
        return count("SELECT COUNT(*) FROM user_account WHERE country_code = ? AND phone = ?", country, phone);
    }

    private int countEmail(String email) {
        return count("SELECT COUNT(*) FROM user_account WHERE email = ?", email);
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
