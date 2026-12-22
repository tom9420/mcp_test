package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 内部入账、扣减、冻结与释放验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class WalletFundsApiTest {

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final long TOKEN_TTL_SECONDS = 60L;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void creditDebitHoldAndPartialReleaseUpdateBalances() throws Exception {
        long userId = openUser("funds-user-1");
        credit(userId, "SC", "10.00", "src-c1", "idem-c1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance_after").value("10.00"));
        debit(userId, "SC", "3.00", "src-d1", "idem-d1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance_after").value("7.00"));
        MvcResult held = hold(userId, "4.00", "redeem-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locked_sc_balance").value("4.00"))
                .andReturn();
        Number holdId = JsonPath.read(held.getResponse().getContentAsString(), "$.data.hold_id");
        release(userId, holdId.longValue(), "1.50", "partial", "rel-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sc_balance").value("4.50"))
                .andExpect(jsonPath("$.data.locked_sc_balance").value("2.50"));
        hold(userId, "4.00", "redeem-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hold_id").value(holdId.longValue()))
                .andExpect(jsonPath("$.data.locked_sc_balance").value("4.00"));
        release(userId, holdId.longValue(), "1.50", "partial", "rel-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sc_balance").value("4.50"))
                .andExpect(jsonPath("$.data.locked_sc_balance").value("2.50"));
        assertSummary(userId, "0", "4.50", "2.50");
    }

    @Test
    void sameIdempotencyKeyDoesNotChangeBalanceTwice() throws Exception {
        long userId = openUser("funds-user-2");
        credit(userId, "GC", "5", "src-c2", "idem-c2").andExpect(status().isOk());
        credit(userId, "GC", "5", "src-c2", "idem-c2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance_after").value("5"));
        assertSummary(userId, "5", "0.00", "0.00");
    }

    @Test
    void mismatchedIdempotencyKeyIsRejectedAndBalanceUnchanged() throws Exception {
        long userId = openUser("funds-user-3");
        credit(userId, "GC", "8", "src-c3", "idem-c3").andExpect(status().isOk());
        credit(userId, "GC", "9", "src-c3b", "idem-c3")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.IDEMPOTENCY_CONFLICT.name()));
        assertSummary(userId, "8", "0.00", "0.00");
    }

    @Test
    void zeroAmountSucceedsWithoutChangingBalance() throws Exception {
        long userId = openUser("funds-user-4");
        credit(userId, "SC", "0.00", "src-z", "idem-z")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance_after").value("0.00"))
                .andExpect(jsonPath("$.data.ledger_id").doesNotExist());
        debit(userId, "SC", "0.00", "src-z-debit", "idem-z")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.IDEMPOTENCY_CONFLICT.name()));
        assertSummary(userId, "0", "0.00", "0.00");
    }

    @Test
    void unopenedWalletFailsAndDoesNotCreateAccount() throws Exception {
        long userId = createUser("funds-user-5");
        credit(userId, "GC", "1", "src-u", "idem-u")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_ACCOUNT_NOT_FOUND.name()));
        String token = issueToken(userId);
        mockMvc.perform(client(get("/api/wallet/summary"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void insufficientDebitAndOverReleaseKeepBalance() throws Exception {
        long userId = openUser("funds-user-6");
        credit(userId, "SC", "2.00", "src-c6", "idem-c6").andExpect(status().isOk());
        debit(userId, "SC", "3.00", "src-d6", "idem-d6")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.INSUFFICIENT_BALANCE.name()));
        MvcResult held =
                hold(userId, "1.00", "redeem-6").andExpect(status().isOk()).andReturn();
        Number holdId = JsonPath.read(held.getResponse().getContentAsString(), "$.data.hold_id");
        release(userId, holdId.longValue(), "1.50", "too-much", "rel-6")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.RELEASE_EXCEEDS_HOLD.name()));
        assertSummary(userId, "0", "1.00", "1.00");
    }

    @Test
    void releaseWithoutIdempotencyKeyOrReasonIsRejected() throws Exception {
        long userId = openUser("funds-user-7");
        mockMvc.perform(internal(post("/api/internal/wallet/release"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":" + userId + ",\"hold_id\":1,\"amount\":1.00,\"reason\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(internal(post("/api/internal/wallet/release"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":"
                                + userId
                                + ",\"hold_id\":1,\"amount\":1.00,\"reason\":\"\",\"idempotency_key\":\"rel-x\"}"))
                .andExpect(status().isBadRequest());
        assertSummary(userId, "0", "0.00", "0.00");
    }

    @Test
    void invalidPrecisionAndMissingTokenDoNotChangeBalance() throws Exception {
        long userId = openUser("funds-user-8");
        credit(userId, "GC", "1.5", "src-p", "idem-p").andExpect(status().isBadRequest());
        credit(userId, "SC", "1.001", "src-p2", "idem-p2").andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/internal/wallet/credit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "GC", "4", "src-auth", "idem-auth")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(internalWrong(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, "GC", "4", "src-auth", "idem-auth")))
                .andExpect(status().isUnauthorized());
        assertSummary(userId, "0", "0.00", "0.00");
    }

    private org.springframework.test.web.servlet.ResultActions credit(
            long userId, String currency, String amount, String sourceId, String idem) throws Exception {
        return mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(creditBody(userId, currency, amount, sourceId, idem)));
    }

    private org.springframework.test.web.servlet.ResultActions debit(
            long userId, String currency, String amount, String sourceId, String idem) throws Exception {
        return mockMvc.perform(internal(post("/api/internal/wallet/debit"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(creditBody(userId, currency, amount, sourceId, idem)));
    }

    private org.springframework.test.web.servlet.ResultActions hold(long userId, String amount, String redeemOrderId)
            throws Exception {
        return mockMvc.perform(internal(post("/api/internal/wallet/hold"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"user_id\":" + userId + ",\"amount\":" + amount + ",\"redeem_order_id\":\"" + redeemOrderId
                        + "\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions release(
            long userId, long holdId, String amount, String reason, String idem) throws Exception {
        return mockMvc.perform(internal(post("/api/internal/wallet/release"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"user_id\":"
                        + userId
                        + ",\"hold_id\":"
                        + holdId
                        + ",\"amount\":"
                        + amount
                        + ",\"reason\":\""
                        + reason
                        + "\",\"idempotency_key\":\""
                        + idem
                        + "\"}"));
    }

    private void assertSummary(long userId, String gc, String sc, String locked) throws Exception {
        String token = issueToken(userId);
        MvcResult result = mockMvc.perform(client(get("/api/wallet/summary"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gcBalance").value(gc))
                .andExpect(jsonPath("$.data.scBalance").value(sc))
                .andExpect(jsonPath("$.data.lockedScBalance").value(locked))
                .andReturn();
        assertEquals(HttpStatus.OK.value(), result.getResponse().getStatus());
    }

    private long openUser(String loginName) throws Exception {
        long userId = createUser(loginName);
        mockMvc.perform(internal(post("/internal/wallet/open"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk());
        return userId;
    }

    private long createUser(String loginName) throws Exception {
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
                        .content("{\"userId\":" + userId + ",\"ttlSeconds\":" + TOKEN_TTL_SECONDS + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(issued.getResponse().getContentAsString(), "$.data.token");
    }

    private static String creditBody(long userId, String currency, String amount, String sourceId, String idem) {
        return "{\"user_id\":"
                + userId
                + ",\"currency\":\""
                + currency
                + "\",\"amount\":"
                + amount
                + ",\"source_id\":\""
                + sourceId
                + "\",\"idempotency_key\":\""
                + idem
                + "\"}";
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "android")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, "device-1");
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }

    private static MockHttpServletRequestBuilder internalWrong(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, "wrong-internal-token");
    }
}
