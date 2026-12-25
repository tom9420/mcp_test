package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.boot.api.support.InMemoryWalletQueryStore;
import com.gameapi.boot.api.support.InMemoryWalletStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.service.AccessTokenService;
import com.gameapi.wallet.model.dto.WalletLedgerRow;
import com.gameapi.wallet.service.WalletQueryStore;
import com.gameapi.wallet.service.WalletStore;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 当前用户资金历史接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class WalletTransactionsApiTest {

    private static final String PATH = "/api/wallet/transactions";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final long TOKEN_TTL_SECONDS = 60L;

    private static final long EXPIRED_TTL_SECONDS = -5L;

    private static final int OLD_LEDGER_DAYS = 40;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WalletStore walletStore;

    @Autowired
    private WalletQueryStore walletQueryStore;

    @Autowired
    private AccessTokenService accessTokenService;

    @AfterEach
    void resetFailFlag() {
        if (walletStore instanceof InMemoryWalletStore memory) {
            memory.setFailReads(false);
        }
    }

    @Test
    void missingAndInvalidTokenAreUnauthorized() throws Exception {
        mockMvc.perform(client(get(PATH))).andExpect(status().isUnauthorized());
        mockMvc.perform(client(get(PATH)).header(AuthHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
        long userId = openUser("tx-expired");
        String expired = accessTokenService.issue(userId, EXPIRED_TTL_SECONDS);
        mockMvc.perform(client(get(PATH)).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.TOKEN_EXPIRED.name()));
    }

    @Test
    void missingClientHeaderIsRejected() throws Exception {
        mockMvc.perform(get(PATH).header(ClientHeaders.APP_VERSION, "1.0.0").header(ClientHeaders.DEVICE_ID, "d1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
    }

    @Test
    void creditHoldAppearsAndHidesInternalFields() throws Exception {
        long userId = openUser("tx-hist-1");
        credit(userId, "SC", "10.00", "src-tx-1", "idem-tx-1");
        hold(userId, "4.00", "redeem-tx-1");
        String token = issueToken(userId);
        MvcResult result = mockMvc.perform(authed(get(PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(20))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list[0].type").value("REDEEM_HOLD"))
                .andExpect(jsonPath("$.data.list[0].balanceAfter").value("6.00"))
                .andExpect(jsonPath("$.data.list[0].balanceBefore").value("10.00"))
                .andReturn();
        assertHidden(result.getResponse().getContentAsString());
    }

    @Test
    void queryUserIdIsIgnored() throws Exception {
        long owner = openUser("tx-owner");
        long other = openUser("tx-other");
        credit(owner, "GC", "3", "src-owner", "idem-owner");
        credit(other, "GC", "9", "src-other", "idem-other");
        String token = issueToken(owner);
        mockMvc.perform(authed(get(PATH).param("userId", Long.toString(other)), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].bizId").value("src-owner"));
    }

    @Test
    void defaultWindowHidesOlderLedgerAndRejectsWideRange() throws Exception {
        long userId = openUser("tx-window");
        addOldLedger(userId);
        String token = issueToken(userId);
        mockMvc.perform(authed(get(PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        mockMvc.perform(authed(
                        get(PATH).param("start", "2026-01-01T00:00:00Z").param("end", "2026-04-03T00:00:00Z"), token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authed(get(PATH).param("pageSize", "51"), token)).andExpect(status().isBadRequest());
    }

    @Test
    void zeroAmountDoesNotAppearAndFailedReadDoesNotReturnEmptyList() throws Exception {
        long userId = openUser("tx-zero");
        credit(userId, "SC", "0.00", "src-zero-tx", "idem-zero-tx");
        String token = issueToken(userId);
        mockMvc.perform(authed(get(PATH), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        ((InMemoryWalletStore) walletStore).setFailReads(true);
        mockMvc.perform(authed(get(PATH), token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_SUMMARY_FAILED.name()))
                .andExpect(jsonPath("$.data.list").doesNotExist());
    }

    @Test
    void missingWalletFailsWithoutOpeningAccount() throws Exception {
        long userId = createUser("tx-missing");
        String token = issueToken(userId);
        mockMvc.perform(authed(get(PATH), token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_SUMMARY_FAILED.name()));
    }

    private void addOldLedger(long userId) {
        InMemoryWalletQueryStore memory = (InMemoryWalletQueryStore) walletQueryStore;
        WalletLedgerRow row = new WalletLedgerRow();
        row.setLedgerId(9_001L);
        row.setUserId(userId);
        row.setCurrency("GC");
        row.setBizType("CREDIT");
        row.setBizId("old-src");
        row.setDirection(1);
        row.setAmount(1L);
        row.setAvailableAfter(1L);
        row.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC).minusDays(OLD_LEDGER_DAYS));
        memory.addLedger(row);
    }

    private static void assertHidden(String body) {
        assertFalse(body.contains("idempotencyKey"));
        assertFalse(body.contains("idemKey"));
        assertFalse(body.contains("frozenAfter"));
        assertFalse(body.contains("lockedScBalance"));
        assertFalse(body.contains("internalFrozenSc"));
        assertFalse(body.contains("\"frozen\""));
    }

    private void credit(long userId, String currency, String amount, String sourceId, String idem) throws Exception {
        mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, currency, amount, sourceId, idem)))
                .andExpect(status().isOk());
    }

    private void hold(long userId, String amount, String redeemOrderId) throws Exception {
        mockMvc.perform(internal(post("/api/internal/wallet/hold"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user_id\":" + userId + ",\"amount\":" + amount + ",\"redeem_order_id\":\""
                                + redeemOrderId + "\"}"))
                .andExpect(status().isOk());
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
        return "{\"user_id\":" + userId + ",\"currency\":\"" + currency + "\",\"amount\":" + amount
                + ",\"source_id\":\"" + sourceId + "\",\"idempotency_key\":\"" + idem + "\"}";
    }

    private static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder builder, String token) {
        return client(builder).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token);
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder.header(ClientHeaders.PLATFORM, "android")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, "device-tx");
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }
}
