package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.boot.api.support.InMemoryAdminStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.UserAccountService;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** 后台登录、JWT 与 RBAC 接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminAuthApiTest {

    private static final String ADMIN_USER = "admin";

    private static final String ADMIN_PASSWORD = "AdminPass1";

    private static final String OPS_USER = "ops-user";

    private static final String OPS_PASSWORD = "OpsPass12";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InMemoryAdminStore adminStore;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private UserAccountService userAccountService;

    @Test
    void loginIssuesJwtAndMeReturnsLatestPermissions() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminGet("/admin/auth/me", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleCode").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data.permissions").isArray());
    }

    @Test
    void missingJwtCannotCallAdminApi() throws Exception {
        mockMvc.perform(get("/admin/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void cEndTokenAndInternalTokenCannotPassAdminAuth() throws Exception {
        long userId = userAccountService
                .createInternal("c-end-admin-reject", "Secret123")
                .getUserId();
        String cEndToken = userAccountService.issueToken(userId, 60L).getToken();
        mockMvc.perform(get("/admin/auth/me").header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + cEndToken))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/auth/me").header(AuthHeaders.INTERNAL_TOKEN, "test-internal-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void encodedAndMatrixAdminPathsStillRequireJwt() throws Exception {
        mockMvc.perform(get("/admin/auth/me").with(rawRequestUri("/%61dmin/auth/me")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/auth/me").with(rawRequestUri("/admin;/auth/me")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/auth/me").with(rawRequestUri("//admin/auth/me")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonSuperAdminSaveReturnsForbidden() throws Exception {
        adminStore.createOperator(OPS_USER, passwordHasher.hash(OPS_PASSWORD), "OPERATIONS");
        String token = login(OPS_USER, OPS_PASSWORD);
        mockMvc.perform(adminPost("/admin/permission/role/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("OPERATIONS", "need-reason")))
                .andExpect(status().isForbidden());
    }

    @Test
    void missingReasonRejectsAndKeepsPermissions() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        List<String> before =
                adminStore.findRoleByCode("OPERATIONS").orElseThrow().getPermissionCodes();
        mockMvc.perform(adminPost("/admin/permission/role/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleCode\":\"OPERATIONS\",\"permissions\":[\"admin.session\"]}"))
                .andExpect(status().isBadRequest());
        assertEquals(
                before, adminStore.findRoleByCode("OPERATIONS").orElseThrow().getPermissionCodes());
    }

    @Test
    void superAdminCannotChangeOwnRolePermissions() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/admin/permission/role/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("SUPER_ADMIN", "self-change")))
                .andExpect(status().isForbidden());
    }

    @Test
    void permissionChangeAppliesOnNextRequest() throws Exception {
        adminStore.createOperator("ops-next", passwordHasher.hash(OPS_PASSWORD), "OPERATIONS");
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        String opsToken = login("ops-next", OPS_PASSWORD);
        mockMvc.perform(adminPost("/admin/permission/role/save", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("OPERATIONS", "grant-save")))
                .andExpect(status().isOk());
        mockMvc.perform(adminGet("/admin/auth/me", opsToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions[?(@=='permission.role.save')]")
                        .exists());
        mockMvc.perform(adminPost("/admin/permission/role/save", opsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("FINANCE", "ops-now-has-save")))
                .andExpect(status().isForbidden());
    }

    @Test
    void disabledOperatorIsRejectedOnNextRequest() throws Exception {
        adminStore.createOperator("ops-disable", passwordHasher.hash(OPS_PASSWORD), "CUSTOMER_SERVICE");
        String token = login("ops-disable", OPS_PASSWORD);
        long operatorId =
                adminStore.findByLoginName("ops-disable").orElseThrow().getOperatorId();
        adminStore.disableOperator(operatorId);
        mockMvc.perform(adminGet("/admin/auth/me", token)).andExpect(status().isUnauthorized());
    }

    @Test
    void revokedRoleIsRejectedOnNextRequest() throws Exception {
        adminStore.createOperator("ops-role", passwordHasher.hash(OPS_PASSWORD), "FINANCE");
        String token = login("ops-role", OPS_PASSWORD);
        adminStore.disableRole("FINANCE");
        mockMvc.perform(adminGet("/admin/auth/me", token)).andExpect(status().isUnauthorized());
        adminStore.ensureCatalog();
    }

    @Test
    void fiveFailuresLockAccount() throws Exception {
        adminStore.createOperator("ops-lock", passwordHasher.hash(OPS_PASSWORD), "RISK");
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/admin/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"loginName\":\"ops-lock\",\"password\":\"WrongPass1\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"ops-lock\",\"password\":\"" + OPS_PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("admin account is locked"));
    }

    @Test
    void logoutInvalidatesJwt() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/admin/auth/logout", token)).andExpect(status().isOk());
        mockMvc.perform(adminGet("/admin/auth/me", token)).andExpect(status().isUnauthorized());
    }

    @Test
    void roleSaveWritesAuditWithoutQueryApi() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);
        mockMvc.perform(adminPost("/admin/permission/role/save", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saveBody("READONLY_AUDIT", "audit-reason")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleId").isNumber());
        long operatorId = adminStore.findByLoginName(ADMIN_USER).orElseThrow().getOperatorId();
        assertFalse(adminStore.auditCount(operatorId) == 0);
        mockMvc.perform(adminGet("/admin/audit/logs", token)).andExpect(status().isNotFound());
    }

    @Test
    void weakPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"admin\",\"password\":\"short\"}"))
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

    private static MockHttpServletRequestBuilder adminGet(String path, String token) {
        return get(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder adminPost(String path, String token) {
        return post(path).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static RequestPostProcessor rawRequestUri(String rawPath) {
        return request -> {
            request.setRequestURI(rawPath);
            return request;
        };
    }

    private static String saveBody(String roleCode, String reason) {
        return "{\"roleCode\":\""
                + roleCode
                + "\",\"permissions\":[\"admin.session\",\"permission.role.save\"],\"reason\":\""
                + reason
                + "\"}";
    }
}
