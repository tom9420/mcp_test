package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.gameapi.boot.api.support.InMemoryBankCardStore;
import com.gameapi.boot.api.support.InMemoryUserStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.BankCardApiCodes;
import com.gameapi.user.service.AccessTokenService;
import com.gameapi.user.service.BankCardService;
import com.gameapi.user.service.UserStore;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 用户侧银行卡查询、首次绑定与更换申请。 */
@SpringBootTest
@AutoConfigureMockMvc
class BankCardApiTest {

    private static final String DEVICE = "device-bank-card";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String QUERY_PATH = "/api/redeem/bank-card";

    private static final String BIND_PATH = "/api/redeem/bank-card/bind";

    private static final String REPLACE_PATH = "/api/redeem/bank-card/replace-request";

    private static final String HOLDER = "Jane Doe";

    private static final String BANK_NAME = "Chase";

    private static final String ROUTING = "021000021";

    private static final String ACCOUNT = "123456789012";

    private static final String BAD_ROUTING = "021000022";

    private static final long EXPIRED_TTL_SECONDS = -5L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserStore userStore;

    @Autowired
    private InMemoryBankCardStore bankCardStore;

    @Autowired
    private AccessTokenService accessTokenService;

    @BeforeEach
    void resetState() {
        bankCardStore.reset();
        if (userStore instanceof InMemoryUserStore memoryUsers) {
            memoryUsers.reset();
        }
    }

    @Test
    void missingTokenIsUnauthorized() throws Exception {
        mockMvc.perform(client(get(QUERY_PATH))).andExpect(status().isUnauthorized());
        mockMvc.perform(client(post(BIND_PATH))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bindJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidAndExpiredTokenAreUnauthorized() throws Exception {
        mockMvc.perform(client(get(QUERY_PATH)).header(AuthHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
        long userId = createInternalUser("bank-expired");
        String expired = accessTokenService.issue(userId, EXPIRED_TTL_SECONDS);
        mockMvc.perform(authed(get(QUERY_PATH), expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.TOKEN_EXPIRED.name()));
    }

    @Test
    void missingClientHeaderIsRejected() throws Exception {
        mockMvc.perform(get(QUERY_PATH)
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, DEVICE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
    }

    @Test
    void unboundQueryReturnsNone() throws Exception {
        String token = issueToken(createInternalUser("bank-none"));
        mockMvc.perform(authed(get(QUERY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bankBindStatus").value("none"))
                .andExpect(jsonPath("$.data.reviewStatus").value("none"))
                .andExpect(jsonPath("$.data.maskedBank").value((Object) null))
                .andExpect(jsonPath("$.data.bankCardId").value((Object) null));
    }

    @Test
    void firstBindSucceedsAndHidesFullAccount() throws Exception {
        String token = issueToken(createInternalUser("bank-bind"));
        ListAppender<ILoggingEvent> logs = attachLogs();
        MvcResult bound = mockMvc.perform(bind(token, bindJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("bound"))
                .andReturn();
        String body = bound.getResponse().getContentAsString();
        assertHidden(body);
        assertLogsHideSecrets(logs);
        String cardId = JsonPath.read(body, "$.data.bankCardId");
        mockMvc.perform(authed(get(QUERY_PATH + "?userId=1"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bankBindStatus").value("bound"))
                .andExpect(jsonPath("$.data.bankCardId").value(cardId))
                .andExpect(jsonPath("$.data.maskedBank.accountMasked").value("****9012"))
                .andExpect(jsonPath("$.data.maskedBank.routingMasked").value("*****0021"))
                .andExpect(jsonPath("$.data.maskedBank.holderMasked").value("J*******"))
                .andExpect(jsonPath("$.data.reviewStatus").value("none"));
        mockMvc.perform(bind(token, bindJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(BankCardApiCodes.BANK_CARD_ALREADY_BOUND.name()));
    }

    @Test
    void invalidRoutingAndAccountAreRejected() throws Exception {
        String token = issueToken(createInternalUser("bank-invalid"));
        mockMvc.perform(bind(token, bindJson(HOLDER, BANK_NAME, BAD_ROUTING, ACCOUNT)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BAD_REQUEST.name()));
        mockMvc.perform(bind(token, bindJson(HOLDER, BANK_NAME, "12345", ACCOUNT)))
                .andExpect(status().isBadRequest());
        MvcResult letters = mockMvc.perform(bind(token, bindJson(HOLDER, BANK_NAME, ROUTING, "12AB5678")))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertFalse(letters.getResponse().getContentAsString().contains("12AB5678"));
        mockMvc.perform(authed(get(QUERY_PATH), token))
                .andExpect(jsonPath("$.data.bankBindStatus").value("none"));
    }

    @Test
    void replaceRequestEntersReviewingAndRejectsRepeat() throws Exception {
        String token = issueToken(createInternalUser("bank-replace"));
        mockMvc.perform(replace(token, "1", "need new card"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(BankCardApiCodes.BANK_CARD_NOT_BOUND.name()));
        String cardId = bindAndReadId(token);
        MvcResult replaced = mockMvc.perform(replace(token, cardId, "lost card"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("reviewing"))
                .andReturn();
        String reviewId = JsonPath.read(replaced.getResponse().getContentAsString(), "$.data.reviewId");
        mockMvc.perform(authed(get(QUERY_PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bankBindStatus").value("reviewing"))
                .andExpect(jsonPath("$.data.reviewStatus").value("reviewing"))
                .andExpect(jsonPath("$.data.reviewId").value(reviewId))
                .andExpect(jsonPath("$.data.maskedBank.accountMasked").value("****9012"));
        mockMvc.perform(replace(token, cardId, "again"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(BankCardApiCodes.BANK_CARD_REPLACE_PENDING.name()));
        mockMvc.perform(bind(token, bindJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(BankCardApiCodes.BANK_CARD_ALREADY_BOUND.name()));
    }

    @Test
    void otherUsersCardIdIsNotFound() throws Exception {
        String owner = issueToken(createInternalUser("bank-owner"));
        String other = issueToken(createInternalUser("bank-other"));
        String cardId = bindAndReadId(owner);
        bindAndReadId(other);
        mockMvc.perform(replace(other, cardId, "steal"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(BankCardApiCodes.BANK_CARD_NOT_FOUND.name()));
    }

    @Test
    void adminAndInternalTokensCannotCallBankCardApis() throws Exception {
        String admin = adminLogin();
        mockMvc.perform(client(get(QUERY_PATH)).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + admin))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(client(get(QUERY_PATH)).header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN))
                .andExpect(status().isUnauthorized());
    }

    private String bindAndReadId(String token) throws Exception {
        MvcResult bound = mockMvc.perform(bind(token, bindJson()))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(bound.getResponse().getContentAsString(), "$.data.bankCardId");
    }

    private MockHttpServletRequestBuilder bind(String token, String json) {
        return authed(post(BIND_PATH), token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }

    private MockHttpServletRequestBuilder replace(String token, String cardId, String reason) {
        return authed(post(REPLACE_PATH), token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bankCardId\":\"" + cardId + "\",\"reason\":\"" + reason + "\"}");
    }

    private static String bindJson() {
        return bindJson(HOLDER, BANK_NAME, ROUTING, ACCOUNT);
    }

    private static String bindJson(String holder, String bankName, String routing, String account) {
        return "{\"holder\":\""
                + holder
                + "\",\"bankName\":\""
                + bankName
                + "\",\"routingNumber\":\""
                + routing
                + "\",\"accountNumber\":\""
                + account
                + "\"}";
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

    private String adminLogin() throws Exception {
        MvcResult result = mockMvc.perform(post("/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"admin\",\"password\":\"AdminPass1\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private static ListAppender<ILoggingEvent> attachLogs() {
        Logger logger = (Logger) LoggerFactory.getLogger(BankCardService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        return appender;
    }

    private static void assertLogsHideSecrets(ListAppender<ILoggingEvent> appender) {
        for (ILoggingEvent event : appender.list) {
            assertHidden(event.getFormattedMessage());
        }
    }

    private static void assertHidden(String text) {
        assertFalse(text.contains(ACCOUNT));
        assertFalse(text.contains(ROUTING));
        assertFalse(text.contains(HOLDER));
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
}
