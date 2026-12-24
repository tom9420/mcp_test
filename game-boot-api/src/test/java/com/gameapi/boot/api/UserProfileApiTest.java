package com.gameapi.boot.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.admin.service.AuthConfigService;
import com.gameapi.boot.api.support.ControllableOauthIdentityVerifier;
import com.gameapi.boot.api.support.ControllableVerifyCodeSender;
import com.gameapi.boot.api.support.InMemoryAuthConfigStore;
import com.gameapi.boot.api.support.InMemoryLoginStore;
import com.gameapi.boot.api.support.InMemoryUserStore;
import com.gameapi.boot.api.support.InMemoryVerifyCodeStore;
import com.gameapi.boot.api.support.InMemoryWalletStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.service.AccessTokenService;
import com.gameapi.user.service.PasswordHasher;
import com.gameapi.user.service.UserLoginAccountStore;
import com.gameapi.user.service.UserStore;
import com.gameapi.wallet.service.WalletStore;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 个人中心概要与安全状态接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class UserProfileApiTest {

    private static final String PHONE = "2025550144";

    private static final String COUNTRY = "1";

    private static final String EMAIL = "Profile@Example.COM";

    private static final String DEVICE = "device-profile";

    private static final String AGREEMENT = "1.0.0";

    private static final String PASSWORD = "Secret123";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final long EXPIRED_TTL_SECONDS = -5L;

    private static final String SUMMARY_PATH = "/api/user/profile/summary";

    private static final String SECURITY_PATH = "/api/user/security/status";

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
    private PasswordHasher passwordHasher;

    @Autowired
    private WalletStore walletStore;

    @Autowired
    private AccessTokenService accessTokenService;

    @BeforeEach
    void resetState() {
        sender.reset();
        codeStore.reset();
        authConfigStore.reset();
        authConfigService.invalidatePublishedCache();
        loginStore.reset();
        oauthVerifier.reset();
        if (userStore instanceof InMemoryUserStore memoryUsers) {
            memoryUsers.reset();
        }
        if (walletStore instanceof InMemoryWalletStore memoryWallet) {
            memoryWallet.setFailReads(false);
        }
    }

    @AfterEach
    void resetWalletFailFlag() {
        if (walletStore instanceof InMemoryWalletStore memoryWallet) {
            memoryWallet.setFailReads(false);
        }
    }

    @Test
    void missingTokenIsUnauthorized() throws Exception {
        mockMvc.perform(client(get(SUMMARY_PATH))).andExpect(status().isUnauthorized());
        mockMvc.perform(client(get(SECURITY_PATH))).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidAndExpiredTokenAreUnauthorized() throws Exception {
        mockMvc.perform(client(get(SUMMARY_PATH)).header(AuthHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
        long userId = createInternalUser("profile-expired");
        String expired = accessTokenService.issue(userId, EXPIRED_TTL_SECONDS);
        mockMvc.perform(client(get(SECURITY_PATH))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.TOKEN_EXPIRED.name()));
    }

    @Test
    void missingClientHeaderIsRejected() throws Exception {
        mockMvc.perform(get(SUMMARY_PATH)
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, DEVICE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
    }

    @Test
    void phoneRegisterSummaryMasksPhoneAndHidesLockedSc() throws Exception {
        String token = registerPhone();
        MvcResult result = mockMvc.perform(authed(get(SUMMARY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registerMethod").value("PHONE"))
                .andExpect(jsonPath("$.data.boundMethod", contains("PHONE")))
                .andExpect(jsonPath("$.data.phoneStatus").value("BOUND"))
                .andExpect(jsonPath("$.data.phoneMasked").value("****0144"))
                .andExpect(jsonPath("$.data.passwordSet").value(false))
                .andExpect(jsonPath("$.data.kycStatus").value("NONE"))
                .andExpect(jsonPath("$.data.vipLevel").value(0))
                .andExpect(jsonPath("$.data.gcBalance").value("0"))
                .andExpect(jsonPath("$.data.scBalance").value("0.00"))
                .andExpect(jsonPath("$.data.accountStatus").value("NORMAL"))
                .andReturn();
        assertHiddenSecrets(result.getResponse().getContentAsString(), PHONE);
    }

    @Test
    void emailRegisterSecurityStatusMasksEmail() throws Exception {
        String token = registerEmail();
        mockMvc.perform(authed(get(SECURITY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registerMethod").value("EMAIL"))
                .andExpect(jsonPath("$.data.boundMethod", contains("EMAIL")))
                .andExpect(jsonPath("$.data.emailMasked").value("p****@example.com"))
                .andExpect(jsonPath("$.data.passwordSet").value(false))
                .andExpect(jsonPath("$.data.lastPasswordUpdate").value((Object) null))
                .andExpect(jsonPath("$.data.gcBalance").doesNotExist());
        mockMvc.perform(authed(get(SUMMARY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phoneStatus").value("UNBOUND"))
                .andExpect(jsonPath("$.data.emailMasked").value("p****@example.com"));
    }

    @Test
    void passwordSetReturnsUtcUpdateAndNeverPlaintext() throws Exception {
        long userId = createInternalUser("profile-password");
        openWallet(userId);
        loginAccountStore.savePasswordHash(userId, passwordHasher.hash(PASSWORD));
        String token = issueToken(userId);
        MvcResult security = mockMvc.perform(authed(get(SECURITY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registerMethod").value("INTERNAL"))
                .andExpect(jsonPath("$.data.boundMethod").isEmpty())
                .andExpect(jsonPath("$.data.passwordSet").value(true))
                .andExpect(jsonPath("$.data.lastPasswordUpdate", endsWith("Z")))
                .andReturn();
        String body = security.getResponse().getContentAsString();
        assertFalse(body.contains(PASSWORD));
        assertFalse(body.contains("passwordHash"));
        mockMvc.perform(authed(get(SUMMARY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.passwordSet").value(true));
    }

    @Test
    void oauthSummaryHasProviderAndNoWalletUntilOpened() throws Exception {
        oauthVerifier.setProviderUserId("google-profile-1");
        MvcResult created =
                mockMvc.perform(oauthLogin()).andExpect(status().isOk()).andReturn();
        String token = JsonPath.read(created.getResponse().getContentAsString(), "$.data.token");
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userInfo.userId");
        mockMvc.perform(authed(get(SECURITY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registerMethod").value("OAUTH"))
                .andExpect(jsonPath("$.data.boundMethod", contains("GOOGLE")))
                .andExpect(jsonPath("$.data.phoneMasked").value((Object) null));
        mockMvc.perform(authed(get(SUMMARY_PATH), token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_SUMMARY_FAILED.name()))
                .andExpect(jsonPath("$.data.gcBalance").doesNotExist());
        openWallet(userId.longValue());
        mockMvc.perform(authed(get(SUMMARY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gcBalance").value("0"));
    }

    @Test
    void walletReadFailureDoesNotZeroSummary() throws Exception {
        String token = registerPhone();
        ((InMemoryWalletStore) walletStore).setFailReads(true);
        mockMvc.perform(authed(get(SUMMARY_PATH), token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_SUMMARY_FAILED.name()))
                .andExpect(jsonPath("$.data.gcBalance").doesNotExist());
        mockMvc.perform(authed(get(SECURITY_PATH), token)).andExpect(status().isOk());
    }

    @Test
    void queryUserIdIsIgnored() throws Exception {
        String token = registerPhone();
        mockMvc.perform(authed(get(SUMMARY_PATH + "?userId=1"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phoneMasked").value("****0144"));
    }

    private String registerPhone() throws Exception {
        String verifyToken = issueVerifyToken("PHONE_REGISTER", PHONE, COUNTRY);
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

    private String registerEmail() throws Exception {
        String verifyToken = issueVerifyToken("EMAIL_REGISTER", EMAIL, null);
        MvcResult created = mockMvc.perform(client(post("/api/auth/register/email"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\""
                                + EMAIL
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

    private String issueVerifyToken(String scene, String target, String country) throws Exception {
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

    private long createInternalUser(String loginName) throws Exception {
        MvcResult created = mockMvc.perform(internal(post("/internal/users"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        return userId.longValue();
    }

    private void openWallet(long userId) throws Exception {
        mockMvc.perform(internal(post("/internal/wallet/open"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk());
    }

    private String issueToken(long userId) throws Exception {
        MvcResult issued = mockMvc.perform(internal(post("/internal/auth/token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(issued.getResponse().getContentAsString(), "$.data.token");
    }

    private MockHttpServletRequestBuilder oauthLogin() {
        return client(post("/api/auth/oauth/login"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"provider\":\"GOOGLE\",\"token\":\"profile-google-token\"}");
    }

    private static void assertHiddenSecrets(String body, String rawPhone) {
        assertFalse(body.contains(rawPhone));
        assertFalse(body.contains("lockedScBalance"));
        assertFalse(body.contains("internalFrozenSc"));
        assertFalse(body.contains("passwordHash"));
        assertFalse(body.contains("\"password\""));
        assertFalse(body.contains("providerUserId"));
    }

    private static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder builder, String token) {
        return client(builder).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "h5")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, DEVICE);
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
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
