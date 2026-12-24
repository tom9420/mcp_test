package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.support.ControllableVerifyCodeSender;
import com.gameapi.boot.api.support.InMemoryAuthConfigStore;
import com.gameapi.boot.api.support.InMemoryLoginStore;
import com.gameapi.boot.api.support.InMemoryUserStore;
import com.gameapi.boot.api.support.InMemoryVerifyCodeStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.PasswordApiCodes;
import com.gameapi.user.service.UserStore;
import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 设置与找回邮箱密码接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthPasswordApiTest {

    private static final String EMAIL = "Reset@Example.COM";

    private static final String OTHER_EMAIL = "other-reset@example.com";

    private static final String MISSING_EMAIL = "missing-reset@example.com";

    private static final String INVALID_TOKEN = "invalid-reset-token";

    private static final String PHONE = "2025550188";

    private static final String COUNTRY = "1";

    private static final String DEVICE = "device-password";

    private static final String AGREEMENT = "1.0.0";

    private static final String PASSWORD = "Secret123";

    private static final String NEW_PASSWORD = "NextPass9";

    private static final String WEAK_SHORT = "Ab1";

    private static final String WEAK_LETTER = "12345678";

    private static final String WEAK_DIGIT = "Password";

    private static final String TOO_LONG = "Abcdefghij12345678901234567890123";

    private static final int LOCK_COUNT = 5;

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
    private InMemoryLoginStore loginStore;

    @BeforeEach
    void resetState() {
        sender.reset();
        codeStore.reset();
        authConfigStore.reset();
        authConfigService.invalidatePublishedCache();
        loginStore.reset();
        if (userStore instanceof InMemoryUserStore memoryUsers) {
            memoryUsers.reset();
        }
    }

    @Test
    void profileSetAllowsPasswordLogin() throws Exception {
        String token = registerEmail(EMAIL);
        sendSetCode(EMAIL, token);
        mockMvc.perform(profileSet(token, sender.lastCode(), PASSWORD, PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.passwordSet").value(true));
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userInfo.passwordSet").value(true));
    }

    @Test
    void authProfileSetAllowsPasswordLogin() throws Exception {
        String token = registerEmail(EMAIL);
        String verifyToken = issuePasswordToken("EMAIL_PASSWORD_SET", EMAIL, token);
        mockMvc.perform(authSet(EMAIL, verifyToken, PASSWORD, PASSWORD, "profile", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andExpect(jsonPath("$.data.resetResult").value(false));
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD)).andExpect(status().isOk());
    }

    @Test
    void resetClearsLockAndAllowsPasswordLogin() throws Exception {
        String token = registerEmail(EMAIL);
        setProfilePassword(token, PASSWORD);
        lockPassword();
        mockMvc.perform(emailCodeLogin(EMAIL)).andExpect(status().isOk());
        codeStore.clearCooldown();
        String verifyToken = issuePasswordToken("EMAIL_PASSWORD_RESET", EMAIL, null);
        mockMvc.perform(authSet(EMAIL, verifyToken, NEW_PASSWORD, NEW_PASSWORD, "reset", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andExpect(jsonPath("$.data.resetResult").value(true));
        assertEquals(0, loginStore.lockOf(userIdOf(EMAIL)).getFailCount());
        assertTrue(loginStore.lockOf(userIdOf(EMAIL)).getLockedUntil() == null);
        mockMvc.perform(emailPasswordLogin(EMAIL, NEW_PASSWORD)).andExpect(status().isOk());
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_INVALID.name()));
    }

    @Test
    void weakPasswordRejectedOnBothApisWithoutConsumingProof() throws Exception {
        String token = registerEmail(EMAIL);
        sendSetCode(EMAIL, token);
        String code = sender.lastCode();
        mockMvc.perform(profileSet(token, code, WEAK_SHORT, WEAK_SHORT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_RULE_INVALID.name()));
        mockMvc.perform(profileSet(token, code, PASSWORD, PASSWORD)).andExpect(status().isOk());
        codeStore.reset();
        String verifyToken = issuePasswordToken("EMAIL_PASSWORD_SET", EMAIL, token);
        mockMvc.perform(authSet(EMAIL, verifyToken, WEAK_LETTER, WEAK_LETTER, "profile", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_RULE_INVALID.name()));
        mockMvc.perform(authSet(EMAIL, verifyToken, WEAK_DIGIT, WEAK_DIGIT, "profile", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_RULE_INVALID.name()));
        mockMvc.perform(authSet(EMAIL, verifyToken, TOO_LONG, TOO_LONG, "profile", token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authSet(EMAIL, verifyToken, NEW_PASSWORD, PASSWORD, "profile", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_CONFIRM_MISMATCH.name()));
        mockMvc.perform(authSet(EMAIL, verifyToken, NEW_PASSWORD, NEW_PASSWORD, "profile", token))
                .andExpect(status().isOk());
    }

    @Test
    void mismatchedSceneAndEmailAreRejected() throws Exception {
        String token = registerEmail(EMAIL);
        registerEmail(OTHER_EMAIL);
        String setToken = issuePasswordToken("EMAIL_PASSWORD_SET", EMAIL, token);
        mockMvc.perform(authSet(EMAIL, setToken, PASSWORD, PASSWORD, "reset", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_TOKEN_INVALID.name()));
        codeStore.clearCooldown();
        String resetToken = issuePasswordToken("EMAIL_PASSWORD_RESET", EMAIL, null);
        mockMvc.perform(authSet(EMAIL, resetToken, PASSWORD, PASSWORD, "profile", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_TOKEN_INVALID.name()));
        mockMvc.perform(authSet(OTHER_EMAIL, setToken, PASSWORD, PASSWORD, "profile", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_EMAIL_MISMATCH.name()));
        mockMvc.perform(authSet(EMAIL, setToken, PASSWORD, PASSWORD, "profile", token))
                .andExpect(status().isOk());
    }

    @Test
    void resetInvalidTokenFailsBeforeAccountLookup() throws Exception {
        registerEmail(EMAIL);
        ((InMemoryUserStore) userStore).markUnavailable(userIdOf(EMAIL));
        mockMvc.perform(authSet(EMAIL, INVALID_TOKEN, PASSWORD, PASSWORD, "reset", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_TOKEN_INVALID.name()));
        String verifyToken = issuePasswordToken("EMAIL_PASSWORD_RESET", EMAIL, null);
        mockMvc.perform(authSet(EMAIL, verifyToken, PASSWORD, PASSWORD, "reset", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_ACCOUNT_DISABLED.name()));
        mockMvc.perform(authSet(EMAIL, verifyToken, PASSWORD, PASSWORD, "reset", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_TOKEN_INVALID.name()));
    }

    @Test
    void resetTokenIsNotRestoredWhenAccountMissing() throws Exception {
        String verifyToken = issuePasswordToken("EMAIL_PASSWORD_RESET", MISSING_EMAIL, null);
        mockMvc.perform(authSet(MISSING_EMAIL, verifyToken, PASSWORD, PASSWORD, "reset", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_TOKEN_INVALID.name()));
        codeStore.clearCooldown();
        registerEmail(MISSING_EMAIL);
        mockMvc.perform(authSet(MISSING_EMAIL, verifyToken, PASSWORD, PASSWORD, "reset", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_TOKEN_INVALID.name()));
        mockMvc.perform(emailPasswordLogin(MISSING_EMAIL, PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_NOT_SET.name()));
    }

    @Test
    void profileRejectsLoginSceneCodeAndMissingEmail() throws Exception {
        String token = registerEmail(EMAIL);
        String loginCode = sendAndReadCode("EMAIL_LOGIN", EMAIL, null);
        mockMvc.perform(profileSet(token, loginCode, PASSWORD, PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_INVALID.name()));
        String phoneToken = registerPhone();
        mockMvc.perform(profileSet(phoneToken, "123456", PASSWORD, PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_EMAIL_REQUIRED.name()));
    }

    @Test
    void reusedProofAndMissingLoginAreRejected() throws Exception {
        String token = registerEmail(EMAIL);
        String verifyToken = issuePasswordToken("EMAIL_PASSWORD_SET", EMAIL, token);
        mockMvc.perform(authSet(EMAIL, verifyToken, PASSWORD, PASSWORD, "profile", token))
                .andExpect(status().isOk());
        mockMvc.perform(authSet(EMAIL, verifyToken, NEW_PASSWORD, NEW_PASSWORD, "profile", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_TOKEN_INVALID.name()));
        mockMvc.perform(profileSet(null, "123456", PASSWORD, PASSWORD)).andExpect(status().isUnauthorized());
        mockMvc.perform(authSet(EMAIL, verifyToken, PASSWORD, PASSWORD, "profile", null))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(client(post("/api/auth/password/email/set"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(authJson(EMAIL, verifyToken, PASSWORD, PASSWORD, "reset")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void concurrentResetConsumesTokenOnce() throws Exception {
        String token = registerEmail(EMAIL);
        setProfilePassword(token, PASSWORD);
        String verifyToken = issuePasswordToken("EMAIL_PASSWORD_RESET", EMAIL, null);
        int successes = runConcurrent(
                () -> mockMvc.perform(authSet(EMAIL, verifyToken, NEW_PASSWORD, NEW_PASSWORD, "reset", null))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        assertEquals(1, successes);
        mockMvc.perform(emailPasswordLogin(EMAIL, NEW_PASSWORD)).andExpect(status().isOk());
    }

    @Test
    void missingHeaderIsRejected() throws Exception {
        mockMvc.perform(
                        post("/api/user/security/password/set")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"emailCode\":\"123456\",\"newPassword\":\"Secret123\",\"confirmPassword\":\"Secret123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
    }

    private void setProfilePassword(String token, String password) throws Exception {
        sendSetCode(EMAIL, token);
        mockMvc.perform(profileSet(token, sender.lastCode(), password, password))
                .andExpect(status().isOk());
        codeStore.reset();
    }

    private void lockPassword() throws Exception {
        for (int i = 0; i < LOCK_COUNT; i++) {
            mockMvc.perform(emailPasswordLogin(EMAIL, "Wrong123")).andExpect(status().isBadRequest());
        }
        mockMvc.perform(emailPasswordLogin(EMAIL, PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.LOGIN_PASSWORD_LOCKED.name()));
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
                .andExpect(jsonPath("$.data.passwordSet").value(false))
                .andReturn();
        codeStore.reset();
        return JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
    }

    private String registerPhone() throws Exception {
        String verifyToken = issueToken("PHONE_REGISTER", PHONE, COUNTRY, null);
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

    private String issuePasswordToken(String scene, String email, String bearer) throws Exception {
        String requestId = sendCode(scene, email, bearer);
        MvcResult verified = mockMvc.perform(client(post("/api/auth/code/verify"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifyJson(scene, email, sender.lastCode(), requestId)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(verified.getResponse().getContentAsString(), "$.data.verifyToken");
    }

    private String issueToken(String scene, String target, String country, String bearer) throws Exception {
        String requestId = sendCode(scene, target, country, bearer);
        MvcResult verified = mockMvc.perform(client(post("/api/auth/code/verify"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifyJson(scene, target, country, sender.lastCode(), requestId)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(verified.getResponse().getContentAsString(), "$.data.verifyToken");
    }

    private void sendSetCode(String email, String token) throws Exception {
        sendCode("EMAIL_PASSWORD_SET", email, token);
    }

    private String sendAndReadCode(String scene, String email, String bearer) throws Exception {
        sendCode(scene, email, bearer);
        return sender.lastCode();
    }

    private String sendCode(String scene, String email, String bearer) throws Exception {
        return sendCode(scene, email, null, bearer);
    }

    private String sendCode(String scene, String target, String country, String bearer) throws Exception {
        MvcResult sent = mockMvc.perform(sendBuilder(scene, target, country, bearer))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
    }

    private MockHttpServletRequestBuilder sendBuilder(String scene, String target, String country, String bearer) {
        MockHttpServletRequestBuilder builder = client(post("/api/auth/code/send"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(sendJson(scene, target, country));
        if (bearer != null) {
            builder.header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + bearer);
        }
        return builder;
    }

    private MockHttpServletRequestBuilder profileSet(String token, String code, String password, String confirm) {
        MockHttpServletRequestBuilder builder = client(post("/api/user/security/password/set"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"emailCode\":\""
                        + code
                        + "\",\"newPassword\":\""
                        + password
                        + "\",\"confirmPassword\":\""
                        + confirm
                        + "\"}");
        if (token != null) {
            builder.header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
        }
        return builder;
    }

    private MockHttpServletRequestBuilder authSet(
            String email, String verifyToken, String password, String confirm, String source, String bearer) {
        MockHttpServletRequestBuilder builder = client(post("/api/auth/password/email/set"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(authJson(email, verifyToken, password, confirm, source));
        if (bearer != null) {
            builder.header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + bearer);
        }
        return builder;
    }

    private MockHttpServletRequestBuilder emailPasswordLogin(String email, String password) {
        return client(post("/api/auth/login/email/password"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private MockHttpServletRequestBuilder emailCodeLogin(String email) throws Exception {
        String verifyToken = issueToken("EMAIL_LOGIN", email, null, null);
        return client(post("/api/auth/login/email/code"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"verifyToken\":\"" + verifyToken + "\"}");
    }

    private long userIdOf(String email) {
        return ((InMemoryUserStore) userStore)
                .findLoginByEmail(email.trim().toLowerCase())
                .orElseThrow()
                .getUserId();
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

    private static String verifyJson(String scene, String target, String code, String requestId) {
        return verifyJson(scene, target, null, code, requestId);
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

    private static String authJson(String email, String verifyToken, String password, String confirm, String source) {
        return "{\"email\":\""
                + email
                + "\",\"verifyToken\":\""
                + verifyToken
                + "\",\"newPassword\":\""
                + password
                + "\",\"confirmPassword\":\""
                + confirm
                + "\",\"source\":\""
                + source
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
