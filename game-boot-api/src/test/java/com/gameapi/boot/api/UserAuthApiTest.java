package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.service.AccessTokenService;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.UserStore;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 内部建号、签发 Token 与登录态校验。 */
@SpringBootTest
@AutoConfigureMockMvc
class UserAuthApiTest {

    private static final String PASSWORD = "Secret123";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final long TOKEN_TTL_SECONDS = 60L;

    private static final long EXPIRED_TTL_SECONDS = -5L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserStore userStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private AccessTokenService accessTokenService;

    @Test
    void createUserIssueAndValidateToken() throws Exception {
        long userId = createUser("seed-user-1", PASSWORD);
        String token = issueToken(userId, TOKEN_TTL_SECONDS);
        MvcResult result = mockMvc.perform(client(get("/api/auth/session"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ApiCodes.OK.name()))
                .andExpect(jsonPath("$.data.userId").value(userId))
                .andReturn();
        assertEquals(HttpStatus.OK.value(), result.getResponse().getStatus());
    }

    @Test
    void expiredTokenCannotAccessLoginApi() throws Exception {
        long userId = createUser("seed-user-2", PASSWORD);
        String token = accessTokenService.issue(userId, EXPIRED_TTL_SECONDS);
        MvcResult result = mockMvc.perform(client(get("/api/auth/session"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.TOKEN_EXPIRED.name()))
                .andReturn();
        assertEquals(HttpStatus.UNAUTHORIZED.value(), result.getResponse().getStatus());
    }

    @Test
    void storedPasswordIsNotPlaintext() throws Exception {
        long userId = createUser("seed-user-3", PASSWORD);
        assertNotEquals(PASSWORD, storedHash(userId));
    }

    @Test
    void storedPasswordIsSlowHash() throws Exception {
        long userId = createUser("seed-user-4", PASSWORD);
        assertTrue(passwordHasher.isSlowHash(storedHash(userId)));
    }

    @Test
    void storedPasswordMatchesOriginal() throws Exception {
        long userId = createUser("seed-user-5", PASSWORD);
        String stored = storedHash(userId);
        assertTrue(passwordHasher.matches(PASSWORD, stored));
    }

    @Test
    void storedPasswordDoesNotContainPlaintext() throws Exception {
        long userId = createUser("seed-user-6", PASSWORD);
        assertFalse(storedHash(userId).contains(PASSWORD));
    }

    @Test
    void internalCreateWithoutTokenIsRejected() throws Exception {
        MvcResult rejected = mockMvc.perform(post("/internal/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"no-token-user\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.UNAUTHORIZED.name()))
                .andReturn();
        assertEquals(HttpStatus.UNAUTHORIZED.value(), rejected.getResponse().getStatus());
    }

    private String storedHash(long userId) {
        return userStore.findPasswordHash(userId).orElse(null);
    }

    private long createUser(String loginName, String password) throws Exception {
        MvcResult created = mockMvc.perform(internal(post("/internal/users"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        return userId.longValue();
    }

    private String issueToken(long userId, long ttlSeconds) throws Exception {
        MvcResult issued = mockMvc.perform(internal(post("/internal/auth/token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + ",\"ttlSeconds\":" + ttlSeconds + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(issued.getResponse().getContentAsString(), "$.data.token");
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "h5")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, "device-1");
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }
}
