package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.support.ControllableVerifyCodeSender;
import com.gameapi.boot.api.support.InMemoryAuthConfigStore;
import com.gameapi.boot.api.support.InMemoryUserStore;
import com.gameapi.boot.api.support.InMemoryVerifyCodeStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.service.UserStore;
import com.gameapi.wallet.service.WalletStore;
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

/** 手机号与邮箱注册接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthRegisterApiTest {

    private static final String PHONE = "2025550108";

    private static final String COUNTRY = "1";

    private static final String EMAIL = "Register@Example.COM";

    private static final String DEVICE = "device-register";

    private static final String AGREEMENT = "1.0.0";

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
    private WalletStore walletStore;

    @BeforeEach
    void resetState() {
        sender.reset();
        codeStore.reset();
        authConfigStore.reset();
        authConfigService.invalidatePublishedCache();
        if (userStore instanceof InMemoryUserStore memoryUsers) {
            memoryUsers.reset();
        }
    }

    @Test
    void phoneRegisterIssuesTokenAndOpensZeroWallet() throws Exception {
        String verifyToken = issuePhoneToken(PHONE);
        MvcResult created = mockMvc.perform(phoneRegister(PHONE, verifyToken, true, AGREEMENT, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.userId").isNumber())
                .andExpect(jsonPath("$.data.passwordSet").doesNotExist())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        String token = JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
        assertTrue(userStore.findPasswordHash(userId.longValue()).isEmpty());
        mockMvc.perform(client(get("/api/auth/session"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(userId.longValue()));
        mockMvc.perform(client(get("/api/wallet/summary"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gcBalance").value("0"))
                .andExpect(jsonPath("$.data.scBalance").value("0.00"));
        assertEquals(0L, walletStore.load(userId.longValue()).getGcAvailable());
    }

    @Test
    void emailRegisterReturnsPasswordSetFalse() throws Exception {
        String verifyToken = issueEmailToken(EMAIL);
        MvcResult created = mockMvc.perform(emailRegister(EMAIL, verifyToken, true, AGREEMENT, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.userId").isNumber())
                .andExpect(jsonPath("$.data.passwordSet").value(false))
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        assertTrue(userStore.findPasswordHash(userId.longValue()).isEmpty());
    }

    @Test
    void uncheckedAgreementCannotRegister() throws Exception {
        String verifyToken = issuePhoneToken(PHONE);
        mockMvc.perform(phoneRegister(PHONE, verifyToken, false, AGREEMENT, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.REGISTER_AGREEMENT_REQUIRED.name()));
    }

    @Test
    void staleAgreementVersionCannotRegister() throws Exception {
        String verifyToken = issueEmailToken(EMAIL);
        mockMvc.perform(emailRegister(EMAIL, verifyToken, true, "9.9.9", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.REGISTER_AGREEMENT_MISMATCH.name()));
    }

    @Test
    void phoneRegisterRejectsPassword() throws Exception {
        String verifyToken = issuePhoneToken(PHONE);
        mockMvc.perform(phoneRegister(PHONE, verifyToken, true, AGREEMENT, "Secret123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.REGISTER_PASSWORD_FORBIDDEN.name()));
    }

    @Test
    void emailRegisterRejectsPassword() throws Exception {
        String verifyToken = issueEmailToken(EMAIL);
        mockMvc.perform(emailRegister(EMAIL, verifyToken, true, AGREEMENT, "Secret123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.REGISTER_PASSWORD_FORBIDDEN.name()));
    }

    @Test
    void duplicatePhoneReturnsConflict() throws Exception {
        String first = issuePhoneToken(PHONE);
        mockMvc.perform(phoneRegister(PHONE, first, true, AGREEMENT, null)).andExpect(status().isOk());
        codeStore.reset();
        String second = issuePhoneToken(PHONE);
        mockMvc.perform(phoneRegister(PHONE, second, true, AGREEMENT, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.PHONE_EXISTS.name()));
    }

    @Test
    void duplicateEmailReturnsConflict() throws Exception {
        String first = issueEmailToken(EMAIL);
        mockMvc.perform(emailRegister(EMAIL, first, true, AGREEMENT, null)).andExpect(status().isOk());
        codeStore.reset();
        String second = issueEmailToken(EMAIL);
        mockMvc.perform(emailRegister(EMAIL, second, true, AGREEMENT, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.EMAIL_EXISTS.name()));
    }

    @Test
    void reusedVerifyTokenCannotRegister() throws Exception {
        String verifyToken = issuePhoneToken(PHONE);
        mockMvc.perform(phoneRegister(PHONE, verifyToken, true, AGREEMENT, null))
                .andExpect(status().isOk());
        mockMvc.perform(phoneRegister("2025550109", verifyToken, true, AGREEMENT, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.REGISTER_TOKEN_INVALID.name()));
    }

    @Test
    void loginSceneTokenCannotRegister() throws Exception {
        String verifyToken = issueToken("PHONE_LOGIN", PHONE, COUNTRY);
        mockMvc.perform(phoneRegister(PHONE, verifyToken, true, AGREEMENT, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.REGISTER_TOKEN_INVALID.name()));
    }

    @Test
    void mismatchedTargetTokenCannotRegister() throws Exception {
        String verifyToken = issuePhoneToken(PHONE);
        mockMvc.perform(phoneRegister("2025550199", verifyToken, true, AGREEMENT, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.REGISTER_TOKEN_INVALID.name()));
    }

    @Test
    void disabledPhoneRegisterIsRejected() throws Exception {
        publish("phoneRegister", "false", "disable-phone-register");
        mockMvc.perform(phoneRegister(PHONE, "unused-token", true, AGREEMENT, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_METHOD_DISABLED.name()));
    }

    @Test
    void missingClientHeaderIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/register/phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(phoneJson(PHONE, "token", true, AGREEMENT, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
    }

    @Test
    void concurrentSameVerifyTokenRegistersOnce() throws Exception {
        String verifyToken = issuePhoneToken(PHONE);
        int successes = runConcurrent(() -> mockMvc.perform(phoneRegister(PHONE, verifyToken, true, AGREEMENT, null))
                .andReturn()
                .getResponse()
                .getStatus());
        assertEquals(1, successes);
    }

    private String issuePhoneToken(String phone) throws Exception {
        return issueToken("PHONE_REGISTER", phone, COUNTRY);
    }

    private String issueEmailToken(String email) throws Exception {
        return issueToken("EMAIL_REGISTER", email, null);
    }

    private String issueToken(String scene, String target, String country) throws Exception {
        MockHttpServletRequestBuilder send = client(post("/api/auth/code/send"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(sendJson(scene, target, country));
        MvcResult sent = mockMvc.perform(send).andExpect(status().isOk()).andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        String code = sender.lastCode();
        MockHttpServletRequestBuilder verify = client(post("/api/auth/code/verify"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(verifyJson(scene, target, country, code, requestId));
        MvcResult verified = mockMvc.perform(verify).andExpect(status().isOk()).andReturn();
        return JsonPath.read(verified.getResponse().getContentAsString(), "$.data.verifyToken");
    }

    private MockHttpServletRequestBuilder phoneRegister(
            String phone, String verifyToken, boolean accepted, String version, String password) {
        return client(post("/api/auth/register/phone"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(phoneJson(phone, verifyToken, accepted, version, password));
    }

    private MockHttpServletRequestBuilder emailRegister(
            String email, String verifyToken, boolean accepted, String version, String password) {
        return client(post("/api/auth/register/email"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(emailJson(email, verifyToken, accepted, version, password));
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

    private static String phoneJson(
            String phone, String verifyToken, boolean accepted, String version, String password) {
        return "{\"phone\":\""
                + phone
                + "\",\"countryCode\":\""
                + COUNTRY
                + "\",\"verifyToken\":\""
                + verifyToken
                + "\",\"agreementAccepted\":"
                + accepted
                + ",\"agreementVersion\":\""
                + version
                + "\""
                + passwordField(password)
                + "}";
    }

    private static String emailJson(
            String email, String verifyToken, boolean accepted, String version, String password) {
        return "{\"email\":\""
                + email
                + "\",\"verifyToken\":\""
                + verifyToken
                + "\",\"agreementAccepted\":"
                + accepted
                + ",\"agreementVersion\":\""
                + version
                + "\""
                + passwordField(password)
                + "}";
    }

    private static String passwordField(String password) {
        if (password == null) {
            return "";
        }
        return ",\"password\":\"" + password + "\"";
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
