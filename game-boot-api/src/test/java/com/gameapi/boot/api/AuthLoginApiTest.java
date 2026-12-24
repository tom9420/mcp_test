package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.support.ControllableOauthIdentityVerifier;
import com.gameapi.boot.api.support.ControllableVerifyCodeSender;
import com.gameapi.boot.api.support.InMemoryAuthConfigStore;
import com.gameapi.boot.api.support.InMemoryLoginStore;
import com.gameapi.boot.api.support.InMemoryOauthAuthCodeStore;
import com.gameapi.boot.api.support.InMemoryUserStore;
import com.gameapi.boot.api.support.InMemoryVerifyCodeStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.constant.LoginLimits;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.UserLoginAccountStore;
import com.gameapi.user.service.UserStore;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 四种登录与第三方登录接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthLoginApiTest {

    private static final String PHONE = "2025550118";

    private static final String COUNTRY = "1";

    private static final String EMAIL = "Login@Example.COM";

    private static final String DEVICE = "device-login";

    private static final String AGREEMENT = "1.0.0";

    private static final String PASSWORD = "Secret123";

    private static final String WRONG_PASSWORD = "Wrong123";

    private static final int LOCK_COUNT = 5;

    private static final int DAILY_CYCLES = 3;

    private static final int CONCURRENT_THREADS = 8;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ControllableVerifyCodeSender sender;

    @Autowired
    private InMemoryVerifyCodeStore codeStore;

    @Autowired
    private InMemoryAuthConfigStore authConfigStore;

    @Autowired
    private AuthConfigService authConfigService;

    @Autowired
    private UserStore userStore;

    @Autowired
    private UserLoginAccountStore loginAccountStore;

    @Autowired
    private InMemoryLoginStore loginStore;

    @Autowired
    private ControllableOauthIdentityVerifier oauthVerifier;

    @Autowired
    private InMemoryOauthAuthCodeStore oauthAuthCodeStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @BeforeEach
    void resetState() {
        sender.reset();
        codeStore.reset();
        authConfigStore.reset();
        authConfigService.invalidatePublishedCache();
        loginStore.reset();
        oauthVerifier.reset();
        oauthAuthCodeStore.reset();
        if (userStore instanceof InMemoryUserStore memoryUsers) {
            memoryUsers.reset();
        }
    }

    @Test
    void phoneLoginIssuesTokenWithoutOpeningWallet() throws Exception {
        registerPhone(PHONE);
        String verifyToken = issueToken("PHONE_LOGIN", PHONE, COUNTRY);
        MvcResult logged = mockMvc.perform(phoneLogin(PHONE, verifyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.userInfo.passwordSet").value(false))
                .andExpect(jsonPath("$.data.userInfo.phoneMasked").value("****0118"))
                .andReturn();
        Number userId = JsonPath.read(logged.getResponse().getContentAsString(), "$.data.userInfo.userId");
        String token = JsonPath.read(logged.getResponse().getContentAsString(), "$.data.token");
        mockMvc.perform(client(get("/api/auth/session"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isOk());
        assertTrue(loginStore.hasDevice(userId.longValue(), DEVICE));
    }

    @Test
    void overlongDeviceIdRejectsLoginBeforeConsumingToken() throws Exception {
        registerPhone(PHONE);
        String verifyToken = issueToken("PHONE_LOGIN", PHONE, COUNTRY);
        String deviceId = "d".repeat(LoginLimits.DEVICE_ID_MAX_LENGTH + 1);
        mockMvc.perform(post("/api/auth/login/phone")
                        .header(ClientHeaders.PLATFORM, "h5")
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, deviceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\""
                                + PHONE
                                + "\",\"countryCode\":\""
                                + COUNTRY
                                + "\",\"verifyToken\":\""
                                + verifyToken
                                + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BAD_REQUEST.name()));
        mockMvc.perform(phoneLogin(PHONE, verifyToken)).andExpect(status().isOk());
    }

    @Test
    void unregisteredPhoneCannotLogin() throws Exception {
        String verifyToken = issueToken("PHONE_LOGIN", PHONE, COUNTRY);
        mockMvc.perform(phoneLogin(PHONE, verifyToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_ACCOUNT_NOT_FOUND.name()));
        mockMvc.perform(phoneLogin(PHONE, verifyToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_TOKEN_INVALID.name()));
    }

    @Test
    void emailCodeLoginSucceedsAndIgnoresPasswordLock() throws Exception {
        long userId = registerEmail(EMAIL);
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        lockPassword(EMAIL);
        String verifyToken = issueToken("EMAIL_LOGIN", EMAIL, null);
        mockMvc.perform(emailCodeLogin(EMAIL, verifyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userInfo.emailMasked").value("l****@example.com"));
    }

    @Test
    void unregisteredEmailCannotLogin() throws Exception {
        String verifyToken = issueToken("EMAIL_LOGIN", EMAIL, null);
        mockMvc.perform(emailCodeLogin(EMAIL, verifyToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_ACCOUNT_NOT_FOUND.name()));
    }

    @Test
    void emailWithoutPasswordCannotUsePasswordLogin() throws Exception {
        registerEmail(EMAIL);
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_NOT_SET.name()));
    }

    @Test
    void unknownEmailAndWrongPasswordShareFailure() throws Exception {
        mockMvc.perform(emailPasswordLogin("missing@example.com", PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_INVALID.name()))
                .andExpect(jsonPath("$.message").value("email or password is incorrect"));
        long userId = registerEmail(EMAIL);
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        mockMvc.perform(emailPasswordLogin(EMAIL, WRONG_PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_INVALID.name()))
                .andExpect(jsonPath("$.message").value("email or password is incorrect"));
    }

    @Test
    void passwordLoginSucceedsAfterPasswordSet() throws Exception {
        long userId = registerEmail(EMAIL);
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userInfo.passwordSet").value(true));
    }

    @Test
    void fiveWrongPasswordsLockAndCodeLoginStillWorks() throws Exception {
        long userId = registerEmail(EMAIL);
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        lockPassword(EMAIL);
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_LOCKED.name()));
        String verifyToken = issueToken("EMAIL_LOGIN", EMAIL, null);
        mockMvc.perform(emailCodeLogin(EMAIL, verifyToken)).andExpect(status().isOk());
        loginStore.expireLock(userId);
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD)).andExpect(status().isOk());
    }

    @Test
    void thirdDailyCycleLocksUntilNextUtcDay() throws Exception {
        long userId = registerEmail(EMAIL);
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        for (int cycle = 0; cycle < DAILY_CYCLES; cycle++) {
            lockPassword(EMAIL);
            loginStore.expireLock(userId);
        }
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_LOCKED.name()));
        assertEquals(DAILY_CYCLES, loginStore.lockOf(userId).getUnlockCycleCount());
    }

    @Test
    void oauthCreatesAccountAndDoesNotMergeOccupiedEmail() throws Exception {
        long emailUserId = registerEmail(EMAIL);
        oauthVerifier.setProviderUserId("google-uid-1");
        oauthVerifier.setEmail(EMAIL.trim().toLowerCase());
        MvcResult created = mockMvc.perform(oauthLogin("GOOGLE", "token-1", "h5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bindPhoneStatus").value("UNBOUND"))
                .andReturn();
        Number oauthUserId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userInfo.userId");
        assertNotEquals(emailUserId, oauthUserId.longValue());
        mockMvc.perform(client(get("/api/wallet/summary"))
                        .header(
                                AuthHeaders.AUTHORIZATION,
                                AuthHeaders.BEARER_PREFIX
                                        + JsonPath.read(created.getResponse().getContentAsString(), "$.data.token")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_SUMMARY_FAILED.name()));
        MvcResult again = mockMvc.perform(oauthLogin("GOOGLE", "token-1", "h5"))
                .andExpect(status().isOk())
                .andReturn();
        Number againId = JsonPath.read(again.getResponse().getContentAsString(), "$.data.userInfo.userId");
        assertEquals(oauthUserId.longValue(), againId.longValue());
        assertTrue(
                loginAccountStore.findLoginByEmail(EMAIL.trim().toLowerCase()).isPresent());
        assertEquals(
                emailUserId,
                loginAccountStore
                        .findLoginByEmail(EMAIL.trim().toLowerCase())
                        .orElseThrow()
                        .getUserId());
    }

    @Test
    void oauthAuthCodeRequiresPkceAndConsumesOnce() throws Exception {
        oauthVerifier.setProviderUserId("google-code-1");
        mockMvc.perform(oauthAuthCode("GOOGLE", "code-1", null, null, "h5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_OAUTH_INVALID.name()));
        mockMvc.perform(oauthAuthCode("GOOGLE", "code-1", "state-1", "verifier-1", "h5"))
                .andExpect(status().isOk());
        mockMvc.perform(oauthAuthCode("GOOGLE", "code-1", "state-1", "verifier-1", "h5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_OAUTH_INVALID.name()));
    }

    @Test
    void appleLoginRejectedOnH5() throws Exception {
        mockMvc.perform(oauthLogin("APPLE", "apple-token", "h5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_METHOD_DISABLED.name()));
        mockMvc.perform(oauthLogin("APPLE", "apple-token", "ios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bindPhoneStatus").value("UNBOUND"));
    }

    @Test
    void disabledPhoneLoginIsRejected() throws Exception {
        publish("phoneLogin", "false", "disable-phone-login");
        mockMvc.perform(phoneLogin(PHONE, "unused-token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_METHOD_DISABLED.name()));
    }

    @Test
    void missingClientHeaderIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login/phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"" + PHONE + "\",\"countryCode\":\"1\",\"verifyToken\":\"t\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
    }

    @Test
    void concurrentSameVerifyTokenLogsInOnce() throws Exception {
        registerPhone(PHONE);
        String verifyToken = issueToken("PHONE_LOGIN", PHONE, COUNTRY);
        int successes = runConcurrent(() -> mockMvc.perform(phoneLogin(PHONE, verifyToken))
                .andReturn()
                .getResponse()
                .getStatus());
        assertEquals(1, successes);
    }

    @Test
    void concurrentOauthFirstLoginCreatesOneAccount() throws Exception {
        oauthVerifier.setProviderUserId("google-race");
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_THREADS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Long>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < CONCURRENT_THREADS; i++) {
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    MvcResult result = mockMvc.perform(oauthLogin("GOOGLE", "token-race", "h5"))
                            .andReturn();
                    if (result.getResponse().getStatus() != 200) {
                        return -1L;
                    }
                    Number userId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.userInfo.userId");
                    return userId.longValue();
                }));
            }
            start.countDown();
            Set<Long> ids = new HashSet<>();
            for (Future<Long> future : futures) {
                long userId = future.get(10, TimeUnit.SECONDS);
                if (userId > 0) {
                    ids.add(userId);
                }
            }
            assertEquals(1, ids.size());
        } finally {
            pool.shutdownNow();
        }
    }

    private void lockPassword(String email) throws Exception {
        for (int i = 0; i < LOCK_COUNT - 1; i++) {
            mockMvc.perform(emailPasswordLogin(email, WRONG_PASSWORD))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_INVALID.name()));
        }
        mockMvc.perform(emailPasswordLogin(email, WRONG_PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_LOCKED.name()));
    }

    private void registerPhone(String phone) throws Exception {
        String verifyToken = issueToken("PHONE_REGISTER", phone, COUNTRY);
        mockMvc.perform(client(post("/api/auth/register/phone"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\""
                                + phone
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

    private long registerEmail(String email) throws Exception {
        String verifyToken = issueToken("EMAIL_REGISTER", email, null);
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

    private MockHttpServletRequestBuilder phoneLogin(String phone, String verifyToken) {
        return client(post("/api/auth/login/phone"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\""
                        + phone
                        + "\",\"countryCode\":\""
                        + COUNTRY
                        + "\",\"verifyToken\":\""
                        + verifyToken
                        + "\"}");
    }

    private MockHttpServletRequestBuilder emailCodeLogin(String email, String verifyToken) {
        return client(post("/api/auth/login/email/code"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"verifyToken\":\"" + verifyToken + "\"}");
    }

    private MockHttpServletRequestBuilder emailPasswordLogin(String email, String password) {
        return client(post("/api/auth/login/email/password"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private MockHttpServletRequestBuilder oauthLogin(String provider, String token, String platform) {
        return post("/api/auth/oauth/login")
                .header(ClientHeaders.PLATFORM, platform)
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, DEVICE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"provider\":\"" + provider + "\",\"token\":\"" + token + "\"}");
    }

    private MockHttpServletRequestBuilder oauthAuthCode(
            String provider, String authCode, String state, String codeVerifier, String platform) {
        StringBuilder body = new StringBuilder("{\"provider\":\"")
                .append(provider)
                .append("\",\"authCode\":\"")
                .append(authCode)
                .append("\"");
        if (state != null) {
            body.append(",\"state\":\"").append(state).append("\"");
        }
        if (codeVerifier != null) {
            body.append(",\"codeVerifier\":\"").append(codeVerifier).append("\"");
        }
        body.append("}");
        return post("/api/auth/oauth/login")
                .header(ClientHeaders.PLATFORM, platform)
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, DEVICE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body.toString());
    }

    private void publish(String key, String value, String reason) throws Exception {
        String token = adminLogin();
        mockMvc.perform(post("/admin/auth/config/save")
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"" + key + "\",\"value\":\"" + value + "\",\"reason\":\"" + reason
                                + "\"}"))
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

    private int runConcurrent(StatusCall call) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_THREADS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < CONCURRENT_THREADS; i++) {
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return call.call();
                }));
            }
            start.countDown();
            int successes = 0;
            for (Future<Integer> future : futures) {
                if (future.get(10, TimeUnit.SECONDS) == 200) {
                    successes++;
                }
            }
            return successes;
        } finally {
            pool.shutdownNow();
        }
    }

    @FunctionalInterface
    private interface StatusCall {
        int call() throws Exception;
    }
}
