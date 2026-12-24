package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.service.VerifyCodeWindows;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 验证码发送与校验接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthCodeApiTest {

    private static final String PHONE = "2025550101";

    private static final String COUNTRY = "1";

    private static final String EMAIL = "User@Example.COM";

    private static final String DEVICE = "device-code";

    private static final int FAIL_LIMIT = 5;

    private static final int DEFAULT_COOLDOWN = 60;

    private static final int WINDOW_GUARD_SECONDS = 3;

    private static final long MILLIS_PER_SECOND = 1000L;

    private static final long SHORT_COOLDOWN_WAIT_MS = 1100L;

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
    private InMemoryUserStore userStore;

    @Autowired
    private InMemoryLoginStore loginStore;

    @BeforeEach
    void resetState() {
        sender.reset();
        codeStore.reset();
        authConfigStore.reset();
        authConfigService.invalidatePublishedCache();
        userStore.reset();
        loginStore.reset();
    }

    @Test
    void sendAndVerifyPhoneCodeIssuesVerifyToken() throws Exception {
        MvcResult sent = sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.codeRequestId").isString())
                .andExpect(jsonPath("$.data.cooldownSeconds").value(DEFAULT_COOLDOWN))
                .andExpect(jsonPath("$.data.code").doesNotExist())
                .andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        String code = sender.lastCode();
        assertNotNull(code);
        mockMvc.perform(verifyBody("PHONE_REGISTER", PHONE, COUNTRY, code, requestId, DEVICE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verifyToken").isString())
                .andExpect(jsonPath("$.serverTime").isString());
        mockMvc.perform(verifyBody("PHONE_REGISTER", PHONE, COUNTRY, code, requestId, DEVICE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_INVALID.name()));
    }

    @Test
    void cooldownRejectsResendWithoutCounting() throws Exception {
        sendPhone("PHONE_LOGIN", PHONE, DEVICE).andExpect(status().isOk());
        sendPhone("PHONE_LOGIN", PHONE, DEVICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_COOLDOWN.name()));
    }

    @Test
    void failedSendDoesNotCountOrOverride() throws Exception {
        publish("smsAccountHourly", "1", "sms-hourly-fail");
        sender.failNext();
        sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_SEND_FAILED.name()));
        sendPhone("PHONE_REGISTER", PHONE, DEVICE).andExpect(status().isOk());
    }

    @Test
    void newCodeOverridesOldCode() throws Exception {
        publish("smsCooldownSeconds", "1", "short-cooldown");
        MvcResult first = sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isOk())
                .andReturn();
        String oldRequest = JsonPath.read(first.getResponse().getContentAsString(), "$.data.codeRequestId");
        String oldCode = sender.lastCode();
        waitPastShortCooldown();
        MvcResult second = sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isOk())
                .andReturn();
        String newRequest = JsonPath.read(second.getResponse().getContentAsString(), "$.data.codeRequestId");
        mockMvc.perform(verifyBody("PHONE_REGISTER", PHONE, COUNTRY, oldCode, oldRequest, DEVICE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_INVALID.name()));
        mockMvc.perform(verifyBody("PHONE_REGISTER", PHONE, COUNTRY, sender.lastCode(), newRequest, DEVICE))
                .andExpect(status().isOk());
    }

    @Test
    void fiveWrongAttemptsInvalidateCode() throws Exception {
        MvcResult sent = sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isOk())
                .andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        String code = sender.lastCode();
        for (int i = 0; i < FAIL_LIMIT; i++) {
            mockMvc.perform(verifyBody("PHONE_REGISTER", PHONE, COUNTRY, "000000", requestId, DEVICE))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ApiCodes.CODE_INVALID.name()));
        }
        mockMvc.perform(verifyBody("PHONE_REGISTER", PHONE, COUNTRY, code, requestId, DEVICE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_INVALID.name()));
    }

    @Test
    void smsAndEmailCountersAreIndependent() throws Exception {
        keepHourWindowOpen();
        publish("smsAccountHourly", "1", "sms-hourly-one");
        publish("smsCooldownSeconds", "1", "sms-cd-one");
        sendPhone("PHONE_REGISTER", PHONE, DEVICE).andExpect(status().isOk());
        waitPastShortCooldown();
        sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_RATE_LIMITED.name()));
        sendEmail("EMAIL_REGISTER", EMAIL, DEVICE).andExpect(status().isOk());
    }

    @Test
    void emailScenesShareEmailCounter() throws Exception {
        keepHourWindowOpen();
        publish("emailAccountHourly", "1", "email-hourly-one");
        publish("emailCooldownSeconds", "1", "email-cd-one");
        sendEmail("EMAIL_REGISTER", EMAIL, DEVICE).andExpect(status().isOk());
        waitPastShortCooldown();
        sendEmail("EMAIL_LOGIN", EMAIL, DEVICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_RATE_LIMITED.name()));
    }

    @Test
    void deviceLimitUsesHeaderDeviceId() throws Exception {
        keepHourWindowOpen();
        publish("smsDeviceHourly", "1", "device-hourly-one");
        publish("smsCooldownSeconds", "1", "sms-cd-device");
        sendPhone("PHONE_REGISTER", "2025550102", DEVICE).andExpect(status().isOk());
        waitPastShortCooldown();
        sendPhone("PHONE_REGISTER", "2025550103", DEVICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_RATE_LIMITED.name()));
        sendPhone("PHONE_REGISTER", "2025550104", "device-other").andExpect(status().isOk());
    }

    @Test
    void passwordSetRequiresLogin() throws Exception {
        sendEmail("EMAIL_PASSWORD_SET", EMAIL, DEVICE)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.UNAUTHORIZED.name()));
        String token = registerEmailAndToken();
        mockMvc.perform(emailSend("EMAIL_PASSWORD_SET", EMAIL, DEVICE)
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isOk());
        mockMvc.perform(emailSend("EMAIL_PASSWORD_SET", "other@example.com", DEVICE)
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(PasswordApiCodes.PASSWORD_EMAIL_MISMATCH.name()));
    }

    @Test
    void phoneBindRequiresLogin() throws Exception {
        sendPhone("PHONE_BIND", PHONE, DEVICE).andExpect(status().isUnauthorized());
    }

    @Test
    void disabledRegisterSwitchRejectsSend() throws Exception {
        publish("phoneRegister", "false", "close-phone-register");
        sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_METHOD_DISABLED.name()));
    }

    @Test
    void publishedCooldownIsUsed() throws Exception {
        publish("smsCooldownSeconds", "90", "cooldown-90");
        sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cooldownSeconds").value(90));
    }

    @Test
    void missingHeaderIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/code/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(phoneJson("PHONE_REGISTER", PHONE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
    }

    @Test
    void storeUnavailableFailsClosed() throws Exception {
        codeStore.markUnavailable();
        sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_STORE_UNAVAILABLE.name()));
    }

    @Test
    void dailyLimitDoesNotRestoreAfterTenHours() throws Exception {
        keepDayWindowOpen();
        publish("smsAccountDaily", "1", "sms-daily-one");
        publish("smsCooldownSeconds", "1", "sms-cd-daily");
        publish("smsDailyFullNoAutoIncrease", "false", "allow-flag-false");
        sendPhone("PHONE_REGISTER", PHONE, DEVICE).andExpect(status().isOk());
        waitPastShortCooldown();
        sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.CODE_RATE_LIMITED.name()));
    }

    @Test
    void oversizedTargetIsRejectedWithoutSend() throws Exception {
        publish("smsAccountHourly", "1", "sms-hourly-oversize");
        String oversized = "1".repeat(129);
        mockMvc.perform(client(post("/api/auth/code/send"), DEVICE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(phoneJson("PHONE_REGISTER", oversized)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BAD_REQUEST.name()));
        assertNull(sender.lastCode());
        sendPhone("PHONE_REGISTER", PHONE, DEVICE).andExpect(status().isOk());
    }

    @Test
    void concurrentVerifySucceedsOnlyOnce() throws Exception {
        MvcResult sent = sendPhone("PHONE_REGISTER", PHONE, DEVICE)
                .andExpect(status().isOk())
                .andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        String code = sender.lastCode();
        int successes = runConcurrent(
                8, () -> mockMvc.perform(verifyBody("PHONE_REGISTER", PHONE, COUNTRY, code, requestId, DEVICE))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        assertEquals(1, successes);
    }

    @Test
    void concurrentIpLimitIsNotPierced() throws Exception {
        keepHourWindowOpen();
        publish("smsIpHourly", "1", "sms-ip-one");
        publish("smsCooldownSeconds", "1", "sms-cd-ip");
        int successes = runConcurrent(6, new IndexedCall() {
            @Override
            public int call(int index) throws Exception {
                return mockMvc.perform(phoneSend("PHONE_REGISTER", "20255502" + index, "device-ip-" + index))
                        .andReturn()
                        .getResponse()
                        .getStatus();
            }
        });
        assertEquals(1, successes);
    }

    @Test
    void concurrentDeviceLimitIsNotPierced() throws Exception {
        keepHourWindowOpen();
        publish("smsDeviceHourly", "1", "sms-device-one");
        publish("smsCooldownSeconds", "1", "sms-cd-device-concurrent");
        int successes = runConcurrent(6, new IndexedCall() {
            @Override
            public int call(int index) throws Exception {
                return mockMvc.perform(phoneSend("PHONE_REGISTER", "20255503" + index, DEVICE))
                        .andReturn()
                        .getResponse()
                        .getStatus();
            }
        });
        assertEquals(1, successes);
    }

    private void waitPastShortCooldown() throws InterruptedException {
        Thread.sleep(SHORT_COOLDOWN_WAIT_MS);
    }

    private void keepHourWindowOpen() throws InterruptedException {
        waitIfWindowEnding(VerifyCodeWindows.hourTtlSeconds(UtcTimes.now()));
    }

    private void keepDayWindowOpen() throws InterruptedException {
        waitIfWindowEnding(VerifyCodeWindows.dayTtlSeconds(UtcTimes.now()));
    }

    private void waitIfWindowEnding(int remainingSeconds) throws InterruptedException {
        if (remainingSeconds <= WINDOW_GUARD_SECONDS) {
            Thread.sleep((remainingSeconds + 1L) * MILLIS_PER_SECOND);
        }
    }

    private ResultActions sendPhone(String scene, String phone, String device) throws Exception {
        return mockMvc.perform(phoneSend(scene, phone, device));
    }

    private ResultActions sendEmail(String scene, String email, String device) throws Exception {
        return mockMvc.perform(emailSend(scene, email, device));
    }

    private MockHttpServletRequestBuilder phoneSend(String scene, String phone, String device) {
        return client(post("/api/auth/code/send"), device)
                .contentType(MediaType.APPLICATION_JSON)
                .content(phoneJson(scene, phone));
    }

    private MockHttpServletRequestBuilder emailSend(String scene, String email, String device) {
        return client(post("/api/auth/code/send"), device)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"scene\":\"" + scene + "\",\"target\":\"" + email + "\"}");
    }

    private MockHttpServletRequestBuilder verifyBody(
            String scene, String target, String country, String code, String requestId, String device) {
        return client(post("/api/auth/code/verify"), device)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"scene\":\""
                        + scene
                        + "\",\"target\":\""
                        + target
                        + "\",\"countryCode\":\""
                        + country
                        + "\",\"code\":\""
                        + code
                        + "\",\"codeRequestId\":\""
                        + requestId
                        + "\"}");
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

    private String registerEmailAndToken() throws Exception {
        MvcResult sent = mockMvc.perform(emailSend("EMAIL_REGISTER", EMAIL, DEVICE))
                .andExpect(status().isOk())
                .andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        MvcResult verified = mockMvc.perform(client(post("/api/auth/code/verify"), DEVICE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scene\":\"EMAIL_REGISTER\",\"target\":\""
                                + EMAIL
                                + "\",\"code\":\""
                                + sender.lastCode()
                                + "\",\"codeRequestId\":\""
                                + requestId
                                + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String verifyToken = JsonPath.read(verified.getResponse().getContentAsString(), "$.data.verifyToken");
        MvcResult created = mockMvc.perform(client(post("/api/auth/register/email"), DEVICE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\""
                                + EMAIL
                                + "\",\"verifyToken\":\""
                                + verifyToken
                                + "\",\"agreementAccepted\":true,\"agreementVersion\":\"1.0.0\"}"))
                .andExpect(status().isOk())
                .andReturn();
        codeStore.reset();
        return JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder, String device) {
        return builder.header(ClientHeaders.PLATFORM, "h5")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, device);
    }

    private static String phoneJson(String scene, String phone) {
        return "{\"scene\":\"" + scene + "\",\"target\":\"" + phone + "\",\"countryCode\":\"" + COUNTRY + "\"}";
    }

    private int runConcurrent(int threads, StatusCall call) throws Exception {
        return runConcurrent(threads, index -> call.call());
    }

    private int runConcurrent(int threads, IndexedCall call) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                int index = i;
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return call.call(index);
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

    @FunctionalInterface
    private interface IndexedCall {
        int call(int index) throws Exception;
    }
}
