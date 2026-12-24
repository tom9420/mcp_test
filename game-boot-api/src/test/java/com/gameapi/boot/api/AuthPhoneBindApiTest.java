package com.gameapi.boot.api;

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

/** 绑定手机号与登录后弹窗接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthPhoneBindApiTest {

    private static final String PHONE = "2025550177";

    private static final String OTHER_PHONE = "2025550178";

    private static final String COUNTRY = "1";

    private static final String EMAIL = "bind@example.com";

    private static final String OTHER_EMAIL = "bind-other@example.com";

    private static final String DEVICE = "device-bind";

    private static final String AGREEMENT = "1.0.0";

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

    @Autowired
    private ControllableOauthIdentityVerifier oauthVerifier;

    @Autowired
    private InMemoryOauthAuthCodeStore oauthAuthCodeStore;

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
    void bindAndCheckRequireLogin() throws Exception {
        mockMvc.perform(client(post("/api/auth/phone/bind"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bindJson(PHONE, "token", "/home")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(client(get("/api/auth/post-login/check").param("entrySource", "HOME")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingHeaderStillRejected() throws Exception {
        mockMvc.perform(get("/api/auth/post-login/check").param("entrySource", "HOME"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
    }

    @Test
    void emailUserCanBindThenLoginByPhone() throws Exception {
        String token = registerEmail(EMAIL);
        String verifyToken = issueBindToken(token, PHONE);
        mockMvc.perform(bind(token, PHONE, verifyToken, "/wallet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bindPhoneStatus").value("BOUND"))
                .andExpect(jsonPath("$.data.returnUrl").value("/wallet"));
        codeStore.reset();
        String loginToken = issueToken("PHONE_LOGIN", PHONE, COUNTRY, null);
        mockMvc.perform(phoneLogin(PHONE, loginToken)).andExpect(status().isOk());
        mockMvc.perform(check(token, "HOME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bindPhonePrompt").value(false))
                .andExpect(jsonPath("$.data.bindRequiredLevel").value("NONE"))
                .andExpect(jsonPath("$.data.kycPopup").value(false))
                .andExpect(jsonPath("$.data.kycUrl").value(""));
    }

    @Test
    void samePhoneCannotBindTwoAccounts() throws Exception {
        registerPhone(PHONE);
        String token = registerEmail(EMAIL);
        String verifyToken = issueBindToken(token, PHONE);
        mockMvc.perform(bind(token, PHONE, verifyToken, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.PHONE_EXISTS.name()));
    }

    @Test
    void registerOrLoginTokenCannotBind() throws Exception {
        String token = registerEmail(EMAIL);
        String registerToken = issueToken("PHONE_REGISTER", OTHER_PHONE, COUNTRY, null);
        mockMvc.perform(bind(token, OTHER_PHONE, registerToken, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BIND_TOKEN_INVALID.name()));
        codeStore.reset();
        String loginToken = issueToken("PHONE_LOGIN", OTHER_PHONE, COUNTRY, null);
        mockMvc.perform(bind(token, OTHER_PHONE, loginToken, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BIND_TOKEN_INVALID.name()));
    }

    @Test
    void alreadyBoundAccountRejectsSecondBind() throws Exception {
        String token = registerEmail(EMAIL);
        String first = issueBindToken(token, PHONE);
        mockMvc.perform(bind(token, PHONE, first, null)).andExpect(status().isOk());
        codeStore.reset();
        String second = issueBindToken(token, OTHER_PHONE);
        mockMvc.perform(bind(token, OTHER_PHONE, second, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.PHONE_ALREADY_BOUND.name()));
    }

    @Test
    void emailHomeOptionalAndFundsRequired() throws Exception {
        String token = registerEmail(EMAIL);
        mockMvc.perform(check(token, "home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kycPopup").value(false))
                .andExpect(jsonPath("$.data.kycUrl").value(""))
                .andExpect(jsonPath("$.data.bindPhonePrompt").value(true))
                .andExpect(jsonPath("$.data.bindRequiredLevel").value("OPTIONAL"));
        mockMvc.perform(check(token, "RECHARGE"))
                .andExpect(jsonPath("$.data.bindRequiredLevel").value("REQUIRED"));
        mockMvc.perform(check(token, "WITHDRAW"))
                .andExpect(jsonPath("$.data.bindRequiredLevel").value("REQUIRED"));
        mockMvc.perform(check(token, "REDEEM"))
                .andExpect(jsonPath("$.data.bindRequiredLevel").value("REQUIRED"));
        mockMvc.perform(check(token, "HOME")).andExpect(status().isOk());
    }

    @Test
    void oauthUnboundIsRequiredAndPhoneUserSkips() throws Exception {
        oauthVerifier.setProviderUserId("google-bind-1");
        MvcResult created = mockMvc.perform(oauthLogin())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bindPhoneStatus").value("UNBOUND"))
                .andReturn();
        String oauthToken = JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
        mockMvc.perform(check(oauthToken, "HOME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bindRequiredLevel").value("REQUIRED"))
                .andExpect(jsonPath("$.data.kycPopup").value(false));
        mockMvc.perform(check(oauthToken, "REDEEM"))
                .andExpect(jsonPath("$.data.bindRequiredLevel").value("REQUIRED"));
        registerPhone(PHONE);
        String phoneToken = loginPhoneUser();
        mockMvc.perform(check(phoneToken, "HOME"))
                .andExpect(jsonPath("$.data.bindPhonePrompt").value(false))
                .andExpect(jsonPath("$.data.bindRequiredLevel").value("NONE"));
    }

    @Test
    void invalidEntrySourceAndReturnUrlRejected() throws Exception {
        String token = registerEmail(OTHER_EMAIL);
        mockMvc.perform(check(token, "STORE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BAD_REQUEST.name()));
        mockMvc.perform(check(token, null)).andExpect(status().isBadRequest());
        String verifyToken = issueBindToken(token, OTHER_PHONE);
        mockMvc.perform(bind(token, OTHER_PHONE, verifyToken, "https://evil.example/x"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(bind(token, OTHER_PHONE, verifyToken, "//evil.example")).andExpect(status().isBadRequest());
    }

    private String loginPhoneUser() throws Exception {
        codeStore.reset();
        String verifyToken = issueToken("PHONE_LOGIN", PHONE, COUNTRY, null);
        MvcResult logged = mockMvc.perform(phoneLogin(PHONE, verifyToken))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(logged.getResponse().getContentAsString(), "$.data.token");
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
                .andReturn();
        codeStore.reset();
        return JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
    }

    private void registerPhone(String phone) throws Exception {
        String verifyToken = issueToken("PHONE_REGISTER", phone, COUNTRY, null);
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

    private String issueBindToken(String userToken, String phone) throws Exception {
        return issueToken("PHONE_BIND", phone, COUNTRY, userToken);
    }

    private String issueToken(String scene, String target, String country, String userToken) throws Exception {
        MockHttpServletRequestBuilder send = client(post("/api/auth/code/send"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(sendJson(scene, target, country));
        if (userToken != null) {
            send = send.header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + userToken);
        }
        MvcResult sent = mockMvc.perform(send).andExpect(status().isOk()).andReturn();
        String requestId = JsonPath.read(sent.getResponse().getContentAsString(), "$.data.codeRequestId");
        MvcResult verified = mockMvc.perform(client(post("/api/auth/code/verify"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifyJson(scene, target, country, sender.lastCode(), requestId)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(verified.getResponse().getContentAsString(), "$.data.verifyToken");
    }

    private MockHttpServletRequestBuilder bind(String token, String phone, String verifyToken, String returnUrl) {
        return client(post("/api/auth/phone/bind"))
                .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bindJson(phone, verifyToken, returnUrl));
    }

    private MockHttpServletRequestBuilder check(String token, String entrySource) {
        MockHttpServletRequestBuilder builder = client(get("/api/auth/post-login/check"))
                .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
        if (entrySource != null) {
            builder = builder.param("entrySource", entrySource);
        }
        return builder;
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

    private MockHttpServletRequestBuilder oauthLogin() {
        return client(post("/api/auth/oauth/login"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"provider\":\"GOOGLE\",\"token\":\"bind-oauth\"}");
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "h5")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, DEVICE);
    }

    private static String bindJson(String phone, String verifyToken, String returnUrl) {
        String extra = returnUrl == null ? "" : ",\"returnUrl\":\"" + returnUrl + "\"";
        return "{\"phone\":\""
                + phone
                + "\",\"countryCode\":\""
                + COUNTRY
                + "\",\"verifyToken\":\""
                + verifyToken
                + "\""
                + extra
                + "}";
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
}
