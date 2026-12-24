package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.admin.service.WalletConfigService;
import com.gameapi.boot.api.support.InMemoryAdminStore;
import com.gameapi.boot.api.support.InMemoryWalletConfigStore;
import com.gameapi.boot.api.support.InMemoryWalletExceptionStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.UserAccountService;
import com.gameapi.wallet.service.WalletStore;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** 后台钱包配置、调账与异常队列接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminWalletApiTest {

    private static final String ADMIN_USER = "admin";

    private static final String ADMIN_PASSWORD = "AdminPass1";

    private static final String CS_USER = "cs-wallet";

    private static final String CS_PASSWORD = "CsPass123";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InMemoryAdminStore adminStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private UserAccountService userAccountService;

    @Autowired
    private WalletStore walletStore;

    @Autowired
    private InMemoryWalletConfigStore walletConfigStore;

    @Autowired
    private WalletConfigService walletConfigService;

    @Autowired
    private InMemoryWalletExceptionStore exceptionStore;

    @BeforeEach
    void resetStores() {
        walletConfigStore.reset();
        walletConfigService.invalidatePublishedCache();
        exceptionStore.reset();
    }

    @Test
    void missingJwtCannotCallWalletAdminApis() throws Exception {
        mockMvc.perform(get("/api/admin/wallet/config")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/wallet/adjust")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adjustBody(1L, "SC", "CREDIT", "1.00", "r")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/wallet/exception")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/wallet/config")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configBody("minRedeemSc", "60.00", "r")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/wallet/exception")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exceptionId\":1,\"action\":\"REVIEWED\",\"reason\":\"r\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cEndTokenAndInternalTokenCannotPassWalletAdminAuth() throws Exception {
        long userId = userAccountService
                .createInternal("c-end-wallet-admin", "Secret123")
                .getUserId();
        String cEndToken = userAccountService.issueToken(userId, 60L).getToken();
        mockMvc.perform(get("/api/admin/wallet/config")
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + cEndToken))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/wallet/config").header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void encodedMatrixAndSlashPathsStillRequireJwt() throws Exception {
        mockMvc.perform(get("/api/admin/wallet/adjust").with(rawRequestUri("/api/%61dmin/wallet/adjust")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/wallet/adjust").with(rawRequestUri("/api/admin;/wallet/adjust")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/wallet/config").with(rawRequestUri("//api/admin/wallet/config")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminJwtWorksWithoutClientHeaders() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminGet("/api/admin/wallet/config", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isArray())
                .andExpect(jsonPath("$.data.configVersion").value(1));
    }

    @Test
    void missingPermissionReturnsForbidden() throws Exception {
        adminStore.createOperator(CS_USER, passwordHasher.hash(CS_PASSWORD), "CUSTOMER_SERVICE");
        String token = login(CS_USER, CS_PASSWORD);
        mockMvc.perform(adminGet("/api/admin/wallet/config", token)).andExpect(status().isForbidden());
        mockMvc.perform(adjust(token, "idem-cs", adjustBody(1L, "SC", "CREDIT", "1.00", "no-perm")))
                .andExpect(status().isForbidden());
    }

    @Test
    void readonlyConfigCannotBePublishedAndWritableKeysCan() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/api/admin/wallet/config", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configBody("gcIntegerOnly", "false", "try-fixed")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(adminPost("/api/admin/wallet/config", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"minRedeemSc\",\"value\":\"60.00\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(adminPost("/api/admin/wallet/config", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configBody("minRedeemSc", "60.00", "raise-min")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishResult").value(true))
                .andExpect(jsonPath("$.data.configVersion").value(2));
        mockMvc.perform(adminPost("/api/admin/wallet/config", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(configBody("pendingRedeemMax", "2", "raise-pending")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configVersion").value(3));
        mockMvc.perform(adminGet("/api/admin/wallet/config", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configVersion").value(3));
    }

    @Test
    void adjustRequiresReasonAndIdempotencyKey() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        long userId = openWallet();
        mockMvc.perform(adminPost("/api/admin/wallet/adjust", token)
                        .header(AuthHeaders.IDEMPOTENCY_KEY, "idem-no-reason")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId
                                + ",\"currency\":\"SC\",\"action\":\"CREDIT\",\"amount\":1.00}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(adminPost("/api/admin/wallet/adjust", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adjustBody(userId, "SC", "CREDIT", "1.00", "need-key")))
                .andExpect(status().isBadRequest());
        assertSummary(userId, "0", "0.00", "0.00");
    }

    @Test
    void creditDebitAndNegativeRejectKeepBalance() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        long userId = openWallet();
        mockMvc.perform(adjust(token, "idem-c1", adjustBody(userId, "SC", "加款", "5.00", "credit")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"));
        mockMvc.perform(adjust(token, "idem-c1", adjustBody(userId, "SC", "加款", "5.00", "credit")))
                .andExpect(status().isOk());
        mockMvc.perform(adjust(token, "idem-c1", adjustBody(userId, "SC", "加款", "6.00", "credit")))
                .andExpect(status().isConflict());
        mockMvc.perform(adjust(token, "idem-d1", adjustBody(userId, "SC", "DEBIT", "9.00", "too-much")))
                .andExpect(status().isConflict());
        mockMvc.perform(adjust(token, "idem-neg", adjustBody(userId, "SC", "CREDIT", "-1.00", "neg")))
                .andExpect(status().isBadRequest());
        assertSummary(userId, "0", "5.00", "0.00");
    }

    @Test
    void unopenedWalletAdjustReturnsNotFound() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adjust(token, "idem-miss", adjustBody(9_001L, "GC", "CREDIT", "1", "missing")))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminHoldIsIsolatedFromRedeemAndScOnly() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        long userId = openWallet();
        mockMvc.perform(adjust(token, "idem-seed", adjustBody(userId, "SC", "CREDIT", "8.00", "seed")))
                .andExpect(status().isOk());
        mockMvc.perform(internalHold(userId, "2.00", "redeem-admin-iso")).andExpect(status().isOk());
        mockMvc.perform(adjust(token, "idem-gc-hold", adjustBody(userId, "GC", "HOLD", "1", "gc-hold")))
                .andExpect(status().isBadRequest());
        MvcResult held = mockMvc.perform(adjust(token, "idem-hold", adjustBody(userId, "SC", "HOLD", "3.00", "hold")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.holdId").isNumber())
                .andReturn();
        Number adminHoldId = JsonPath.read(held.getResponse().getContentAsString(), "$.data.holdId");
        mockMvc.perform(adjust(token, "idem-hold", adjustBody(userId, "SC", "HOLD", "3.00", "hold")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.holdId").value(adminHoldId.longValue()));
        mockMvc.perform(adjust(token, "idem-rel-miss", adjustBody(userId, "SC", "RELEASE", "1.00", "no-hold")))
                .andExpect(status().isBadRequest());
        long redeemHoldId = redeemHoldId(userId);
        mockMvc.perform(adjust(token, "idem-rel-redeem", releaseBody(userId, redeemHoldId, "1.00", "steal-redeem")))
                .andExpect(status().isNotFound());
        mockMvc.perform(adjust(
                        token, "idem-rel-admin", releaseBody(userId, adminHoldId.longValue(), "1.00", "release-admin")))
                .andExpect(status().isOk());
        assertSummary(userId, "0", "4.00", "4.00");
    }

    @Test
    void exceptionQueueStartsEmptyAndProcessDoesNotChangeBalance() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        long userId = openWallet();
        mockMvc.perform(adjust(token, "idem-ex-seed", adjustBody(userId, "SC", "CREDIT", "4.00", "seed")))
                .andExpect(status().isOk());
        mockMvc.perform(adminGet("/api/admin/wallet/exception", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isEmpty());
        mockMvc.perform(post("/api/admin/wallet/exception/register")
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
        long exceptionId = exceptionStore.insertPending(userId, "SC", "RECON_DIFF", "seed");
        mockMvc.perform(adminGet("/api/admin/wallet/exception", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].exceptionId").value(exceptionId));
        mockMvc.perform(adminPost("/api/admin/wallet/exception", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exceptionId\":" + exceptionId + ",\"action\":\"REVIEWED\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(adminPost("/api/admin/wallet/exception", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exceptionId\":" + exceptionId + ",\"action\":\"CREDIT\",\"reason\":\"bad\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(adminPost("/api/admin/wallet/exception", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"exceptionId\":" + exceptionId + ",\"action\":\"REVIEWED\",\"reason\":\"checked\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.processStatus").value("PROCESSED"));
        mockMvc.perform(adminPost("/api/admin/wallet/exception", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"exceptionId\":" + exceptionId + ",\"action\":\"REVIEWED\",\"reason\":\"checked\"}"))
                .andExpect(status().isOk());
        assertEquals(1, exceptionStore.actionCount(exceptionId));
        assertTrue(exceptionStore.findById(exceptionId).isPresent());
        assertSummary(userId, "0", "4.00", "0.00");
    }

    private long openWallet() throws Exception {
        MvcResult created = mockMvc.perform(post("/internal/users")
                        .header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"wallet-admin-" + System.nanoTime() + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        walletStore.openIfAbsent(userId.longValue());
        return userId.longValue();
    }

    private long redeemHoldId(long userId) throws Exception {
        MvcResult held = mockMvc.perform(internalHold(userId, "2.00", "redeem-admin-iso"))
                .andExpect(status().isOk())
                .andReturn();
        Number holdId = JsonPath.read(held.getResponse().getContentAsString(), "$.data.hold_id");
        return holdId.longValue();
    }

    private MockHttpServletRequestBuilder internalHold(long userId, String amount, String redeemOrderId) {
        return post("/api/internal/wallet/hold")
                .header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"user_id\":" + userId + ",\"amount\":" + amount + ",\"redeem_order_id\":\"" + redeemOrderId
                        + "\"}");
    }

    private void assertSummary(long userId, String gc, String sc, String locked) throws Exception {
        String token = userAccountService.issueToken(userId, 60L).getToken();
        mockMvc.perform(get("/api/wallet/summary")
                        .header(ClientHeaders.PLATFORM, "android")
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, "device-admin-wallet")
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gcBalance").value(gc))
                .andExpect(jsonPath("$.data.scBalance").value(sc))
                .andExpect(jsonPath("$.data.lockedScBalance").value(locked));
    }

    private String login(String loginName, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private static MockHttpServletRequestBuilder adminGet(String path, String token) {
        return get(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder adminPost(String path, String token) {
        return post(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder adjust(String token, String idemKey, String body) {
        return adminPost("/api/admin/wallet/adjust", token)
                .header(AuthHeaders.IDEMPOTENCY_KEY, idemKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private static String adjustBody(long userId, String currency, String action, String amount, String reason) {
        return "{\"userId\":"
                + userId
                + ",\"currency\":\""
                + currency
                + "\",\"action\":\""
                + action
                + "\",\"amount\":"
                + amount
                + ",\"reason\":\""
                + reason
                + "\"}";
    }

    private static String releaseBody(long userId, long holdId, String amount, String reason) {
        return "{\"userId\":"
                + userId
                + ",\"currency\":\"SC\",\"action\":\"RELEASE\",\"amount\":"
                + amount
                + ",\"reason\":\""
                + reason
                + "\",\"holdId\":"
                + holdId
                + "}";
    }

    private static String configBody(String configKey, String value, String reason) {
        return "{\"configKey\":\"" + configKey + "\",\"value\":\"" + value + "\",\"reason\":\"" + reason + "\"}";
    }

    private static RequestPostProcessor rawRequestUri(String rawPath) {
        return request -> {
            request.setRequestURI(rawPath);
            return request;
        };
    }
}
