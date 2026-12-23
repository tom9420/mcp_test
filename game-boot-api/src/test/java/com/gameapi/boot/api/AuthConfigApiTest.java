package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.support.InMemoryAdminStore;
import com.gameapi.boot.api.support.InMemoryAuthConfigStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.user.service.PasswordHasher;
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

/** 登录注册配置读取与后台发布验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthConfigApiTest {

    private static final String ADMIN_USER = "admin";

    private static final String ADMIN_PASSWORD = "AdminPass1";

    private static final String CS_USER = "cs-user";

    private static final String CS_PASSWORD = "CsPass123";

    private static final int DEFAULT_SMS_HOURLY = 5;

    private static final int DEFAULT_SMS_COOLDOWN = 60;

    private static final int DEFAULT_PASSWORD_MIN = 8;

    private static final int OPS_SMS_HOURLY = 6;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InMemoryAdminStore adminStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private InMemoryAuthConfigStore authConfigStore;

    @Autowired
    private AuthConfigService authConfigService;

    @BeforeEach
    void resetConfig() {
        authConfigStore.reset();
        authConfigService.invalidatePublishedCache();
    }

    @Test
    void clientCanReadPublishedSwitchesLimitsAndAgreement() throws Exception {
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_IOS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authMethods.phoneLogin").value(true))
                .andExpect(jsonPath("$.data.authMethods.appleLogin").value(true))
                .andExpect(jsonPath("$.data.limits.sms.accountHourly").value(DEFAULT_SMS_HOURLY))
                .andExpect(jsonPath("$.data.limits.sms.cooldownSeconds").value(DEFAULT_SMS_COOLDOWN))
                .andExpect(jsonPath("$.data.agreementVersion").value("1.0.0"))
                .andExpect(jsonPath("$.data.fixedRules.passwordMinLength").value(DEFAULT_PASSWORD_MIN))
                .andExpect(jsonPath("$.serverTime").isString());
    }

    @Test
    void missingClientHeaderRejectsConfigRead() throws Exception {
        mockMvc.perform(get("/api/auth/config")).andExpect(status().isBadRequest());
    }

    @Test
    void appleLoginHiddenOnNonIos() throws Exception {
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_H5))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authMethods.appleLogin").value(false));
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_ANDROID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authMethods.appleLogin").value(false));
    }

    @Test
    void missingJwtCannotSaveConfig() throws Exception {
        mockMvc.perform(post("/admin/auth/config/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("smsCooldownSeconds", "90", "need-login")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingPermissionReturnsForbidden() throws Exception {
        adminStore.createOperator(CS_USER, passwordHasher.hash(CS_PASSWORD), "CUSTOMER_SERVICE");
        String token = login(CS_USER, CS_PASSWORD);
        mockMvc.perform(adminPost("/admin/auth/config/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("smsCooldownSeconds", "90", "no-permission")))
                .andExpect(status().isForbidden());
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_IOS))
                .andExpect(jsonPath("$.data.limits.sms.cooldownSeconds").value(DEFAULT_SMS_COOLDOWN));
    }

    @Test
    void missingReasonRejectsAndKeepsValue() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/admin/auth/config/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"smsCooldownSeconds\",\"value\":\"90\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_IOS))
                .andExpect(jsonPath("$.data.limits.sms.cooldownSeconds").value(DEFAULT_SMS_COOLDOWN));
    }

    @Test
    void readonlyRuleCannotBePublished() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/admin/auth/config/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("passwordMinLength", "10", "try-fixed")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_IOS))
                .andExpect(jsonPath("$.data.fixedRules.passwordMinLength").value(DEFAULT_PASSWORD_MIN));
    }

    @Test
    void publishUpdatesClientReadAndWritesAudit() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/admin/auth/config/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("agreementVersion", "1.0.1", "bump-agreement")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.result").value(true));
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_IOS))
                .andExpect(jsonPath("$.data.agreementVersion").value("1.0.1"));
        long operatorId = adminStore.findByLoginName(ADMIN_USER).orElseThrow().getOperatorId();
        String audit = adminStore.lastAudit(operatorId);
        assertTrue(audit.contains("bump-agreement"));
        assertTrue(audit.contains("agreementVersion=1.0.0"));
        assertTrue(audit.contains("agreementVersion=1.0.1"));
        mockMvc.perform(adminGet("/admin/audit/logs", token)).andExpect(status().isNotFound());
    }

    @Test
    void operationsRoleCanPublish() throws Exception {
        adminStore.createOperator("ops-config", passwordHasher.hash("OpsPass12"), "OPERATIONS");
        String token = login("ops-config", "OpsPass12");
        mockMvc.perform(adminPost("/admin/auth/config/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("smsAccountHourly", "6", "ops-publish")))
                .andExpect(status().isOk());
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_H5))
                .andExpect(jsonPath("$.data.limits.sms.accountHourly").value(OPS_SMS_HOURLY));
    }

    @Test
    void overlongReasonIsRejected() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        String overlong = "r".repeat(256);
        mockMvc.perform(adminPost("/admin/auth/config/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("smsCooldownSeconds", "90", overlong)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_IOS))
                .andExpect(jsonPath("$.data.limits.sms.cooldownSeconds").value(DEFAULT_SMS_COOLDOWN));
    }

    @Test
    void agreementVersionRejectsScriptChars() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/admin/auth/config/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("agreementVersion", "1.0.0<script>", "bad-agreement")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(clientGet("/api/auth/config", ClientHeaders.PLATFORM_IOS))
                .andExpect(jsonPath("$.data.agreementVersion").value("1.0.0"));
    }

    @Test
    void zeroLimitIsRejected() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/admin/auth/config/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("smsAccountHourly", "0", "bad-limit")))
                .andExpect(status().isBadRequest());
    }

    private String login(String loginName, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private static MockHttpServletRequestBuilder clientGet(String path, String platform) {
        return get(path)
                .header(ClientHeaders.PLATFORM, platform)
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, "device-config");
    }

    private static MockHttpServletRequestBuilder adminGet(String path, String token) {
        return get(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder adminPost(String path, String token) {
        return post(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static String saveBody(String configKey, String value, String reason) {
        return "{\"configKey\":\"" + configKey + "\",\"value\":\"" + value + "\",\"reason\":\"" + reason + "\"}";
    }
}
