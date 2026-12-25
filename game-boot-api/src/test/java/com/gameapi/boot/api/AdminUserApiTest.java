package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.boot.api.support.InMemoryAdminStore;
import com.gameapi.boot.api.support.InMemoryUserRestrictionStore;
import com.gameapi.boot.api.support.InMemoryUserStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.user.enums.UserRestrictionType;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.UserLoginAccountStore;
import com.gameapi.user.service.UserStore;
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

/** 后台用户列表、详情、限制与内部冻结接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminUserApiTest {

    private static final String ADMIN_USER = "admin";

    private static final String ADMIN_PASSWORD = "AdminPass1";

    private static final String OPS_PASSWORD = "OpsPass12";

    private static final String PHONE = "2025550188";

    private static final String COUNTRY = "1";

    private static final String EMAIL = "admin-user@example.com";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String DEVICE = "device-admin-user";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InMemoryAdminStore adminStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private UserStore userStore;

    @Autowired
    private UserLoginAccountStore loginAccountStore;

    @Autowired
    private InMemoryUserRestrictionStore restrictionStore;

    @BeforeEach
    void resetRestrictions() {
        restrictionStore.reset();
        if (userStore instanceof InMemoryUserStore memoryUsers) {
            memoryUsers.reset();
        }
        adminStore.ensureCatalog();
    }

    @Test
    void unauthenticatedAndForeignTokensAreRejected() throws Exception {
        mockMvc.perform(get("/admin/user/list").param("uid", "1")).andExpect(status().isUnauthorized());
        long userId = createPhoneUser();
        String userToken = issueToken(userId);
        mockMvc.perform(get("/admin/user/detail")
                        .param("userId", Long.toString(userId))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + userToken))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/user/internal-freeze")
                        .param("userId", Long.toString(userId))
                        .header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingPermissionReturnsForbidden() throws Exception {
        adminStore.createOperator("channel-ops", passwordHasher.hash(OPS_PASSWORD), "CHANNEL_OPERATIONS");
        String token = login("channel-ops", OPS_PASSWORD);
        mockMvc.perform(adminGet("/admin/user/list", token).param("status", "1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(adminGet("/admin/user/detail", token).param("userId", "1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(adminPost("/admin/user/status/update", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restrictBody(1L, "LOGIN", "ACTIVE", "risk", 60L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void listRequiresConditionAndMasksContacts() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminGet("/admin/user/list", token)).andExpect(status().isBadRequest());
        long userId = createPhoneUser();
        MvcResult result = mockMvc.perform(adminGet("/admin/user/list", token).param("uid", Long.toString(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].userId").value(userId))
                .andExpect(jsonPath("$.data.list[0].phoneMasked").value("****0188"))
                .andReturn();
        String body = result.getResponse().getContentAsString();
        assertFalse(body.contains(PHONE));
        assertFalse(body.contains("password"));
    }

    @Test
    void detailHidesFreezeWithoutPermissionAndShowsPlaceholders() throws Exception {
        adminStore.createOperator("ops-view", passwordHasher.hash(OPS_PASSWORD), "OPERATIONS");
        String opsToken = login("ops-view", OPS_PASSWORD);
        long userId = createPhoneUser();
        openWallet(userId);
        credit(userId, "10.00");
        hold(userId, "4.00", "redeem-admin-1");
        MvcResult hidden = mockMvc.perform(
                        adminGet("/admin/user/detail", opsToken).param("userId", Long.toString(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kyc.kycStatus").value("NONE"))
                .andExpect(jsonPath("$.data.vipLevel").value(0))
                .andExpect(jsonPath("$.data.wallet.gcBalance").value("0"))
                .andExpect(jsonPath("$.data.wallet.scBalance").value("6.00"))
                .andReturn();
        assertNoFreezeFields(hidden.getResponse().getContentAsString());
        mockMvc.perform(adminGet("/admin/user/internal-freeze", opsToken).param("userId", Long.toString(userId)))
                .andExpect(status().isForbidden())
                .andExpect(result -> assertNoFreezeFields(result.getResponse().getContentAsString()));
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminGet("/admin/user/detail", adminToken).param("userId", Long.toString(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.internalFreeze").value("4.00"));
        mockMvc.perform(adminGet("/admin/user/internal-freeze", adminToken).param("userId", Long.toString(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.internalFreeze").value("4.00"))
                .andExpect(jsonPath("$.data.list[0].bizType").value("REDEEM_HOLD"));
        hold(userId, "1.00", "redeem-admin-2");
        mockMvc.perform(adminGet("/admin/user/internal-freeze", adminToken)
                        .param("userId", Long.toString(userId))
                        .param("page", "1")
                        .param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list.length()").value(1))
                .andExpect(jsonPath("$.data.list[0].amount").value("1.00"));
        mockMvc.perform(adminGet("/admin/user/internal-freeze", adminToken)
                        .param("userId", Long.toString(userId))
                        .param("page", "2")
                        .param("pageSize", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list.length()").value(1))
                .andExpect(jsonPath("$.data.list[0].amount").value("4.00"));
    }

    @Test
    void walletMissingReturnsNullWithoutZeroBalance() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        long userId = createInternalUser("no-wallet-user");
        MvcResult result = mockMvc.perform(adminGet("/admin/user/detail", token).param("userId", Long.toString(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.wallet").doesNotExist())
                .andReturn();
        assertFalse(result.getResponse().getContentAsString().contains("\"gcBalance\":\"0\""));
    }

    @Test
    void restrictionRequiresReasonAndDuration() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        long userId = createInternalUser("restrict-missing");
        mockMvc.perform(adminPost("/admin/user/status/update", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + ",\"restrictionType\":\"LOGIN\",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(adminPost("/admin/user/status/update", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restrictBody(userId, "LOGIN", "ACTIVE", "risk", null)))
                .andExpect(status().isBadRequest());
        assertTrue(restrictionStore.size() == 0);
    }

    @Test
    void loginRestrictionBlocksLoginAndExistingToken() throws Exception {
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        long userId = createPhoneUser();
        String userToken = issueToken(userId);
        mockMvc.perform(adminPost("/admin/user/status/update", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restrictBody(userId, "LOGIN", "ACTIVE", "abuse", 3600L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.auditId").isNumber());
        mockMvc.perform(adminPost("/admin/user/status/update", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(restrictBody(userId, "LOGIN", "ACTIVE", "abuse", 3600L)))
                .andExpect(status().isOk());
        assertTrue(restrictionStore.size() == 1);
        mockMvc.perform(internal(post("/internal/auth/token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(client(get("/api/auth/session"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + userToken))
                .andExpect(status().isBadRequest());
        restrictionStore.expire(userId, UserRestrictionType.LOGIN);
        mockMvc.perform(client(get("/api/auth/session"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + userToken))
                .andExpect(status().isOk());
        mockMvc.perform(adminGet("/admin/user/detail", adminToken).param("userId", Long.toString(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profile.accountStatus").value("NORMAL"));
    }

    @Test
    void emailListDoesNotReturnRawEmail() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        createEmailUser();
        MvcResult result = mockMvc.perform(adminGet("/admin/user/list", token).param("email", EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].emailMasked").value("a****@example.com"))
                .andReturn();
        assertFalse(result.getResponse().getContentAsString().contains(EMAIL));
    }

    private long createPhoneUser() throws Exception {
        long userId = createInternalUser("phone-seed-" + PHONE);
        loginAccountStore.bindPhone(userId, COUNTRY, PHONE);
        return userId;
    }

    private void createEmailUser() throws Exception {
        long userId = createInternalUser("email-seed");
        if (userStore instanceof InMemoryUserStore memoryUsers) {
            memoryUsers.bindEmail(userId, EMAIL);
        }
    }

    private long createInternalUser(String loginName) throws Exception {
        MvcResult created = mockMvc.perform(internal(post("/internal/users"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        return userId.longValue();
    }

    private String issueToken(long userId) throws Exception {
        MvcResult issued = mockMvc.perform(internal(post("/internal/auth/token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(issued.getResponse().getContentAsString(), "$.data.token");
    }

    private void openWallet(long userId) throws Exception {
        mockMvc.perform(internal(post("/internal/wallet/open"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk());
    }

    private void credit(long userId, String amount) throws Exception {
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":" + userId + ",\"currency\":\"SC\",\"amount\":" + amount
                                + ",\"source_id\":\"src-admin\",\"idempotency_key\":\"idem-admin-c\"}"))
                .andExpect(status().isOk());
    }

    private void hold(long userId, String amount, String redeemOrderId) throws Exception {
        mockMvc.perform(internal(post("/api/internal/wallet/hold"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":" + userId + ",\"amount\":" + amount + ",\"redeem_order_id\":\""
                                + redeemOrderId + "\"}"))
                .andExpect(status().isOk());
    }

    private String login(String loginName, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private long adminOperatorId() {
        return adminStore.findByLoginName(ADMIN_USER).orElseThrow().getOperatorId();
    }

    private static MockHttpServletRequestBuilder adminGet(String path, String token) {
        return get(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder adminPost(String path, String token) {
        return post(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "h5")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, DEVICE);
    }

    private MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }

    private static String restrictBody(long userId, String type, String status, String reason, Long duration) {
        String durationJson = duration == null ? "" : ",\"duration\":" + duration;
        return "{\"userId\":" + userId + ",\"restrictionType\":\"" + type + "\",\"status\":\"" + status
                + "\",\"reason\":\"" + reason + "\"" + durationJson + "}";
    }

    private static void assertNoFreezeFields(String body) {
        assertFalse(body.contains("internalFreeze"));
        assertFalse(body.contains("internalFrozenSc"));
        assertFalse(body.contains("lockedScBalance"));
        assertFalse(body.contains("frozen"));
    }
}
