package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.boot.api.support.InMemoryWalletQueryStore;
import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.user.service.AccessTokenService;
import com.gameapi.wallet.enums.VendorTxAction;
import com.gameapi.wallet.enums.VendorTxStatus;
import com.gameapi.wallet.model.dto.VendorTxOrderRow;
import com.gameapi.wallet.service.WalletQueryStore;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 个人中心交易记录接口验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class UserTransactionsApiTest {

    private static final String PATH = "/api/user/transactions";

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final long TOKEN_TTL_SECONDS = 60L;

    private static final long EXPIRED_TTL_SECONDS = -5L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WalletQueryStore walletQueryStore;

    @Autowired
    private AccessTokenService accessTokenService;

    @Test
    void missingAndExpiredTokenAreUnauthorized() throws Exception {
        mockMvc.perform(client(get(PATH))).andExpect(status().isUnauthorized());
        long userId = openUser("utx-expired");
        String expired = accessTokenService.issue(userId, EXPIRED_TTL_SECONDS);
        mockMvc.perform(client(get(PATH)).header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.TOKEN_EXPIRED.name()));
    }

    @Test
    void redeemHoldIsVisibleAndPurchaseRewardStayEmpty() throws Exception {
        long userId = openUser("utx-redeem");
        credit(userId, "SC", "8.00", "src-utx", "idem-utx");
        hold(userId, "3.00", "redeem-utx");
        String token = issueToken(userId);
        MvcResult redeem = mockMvc.perform(authed(get(PATH).param("type", "REDEEM"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].type").value("REDEEM"))
                .andExpect(jsonPath("$.data.list[0].redeemAction").value("HOLD"))
                .andExpect(jsonPath("$.data.list[0].balanceAfter").value("5.00"))
                .andReturn();
        assertHidden(redeem.getResponse().getContentAsString());
        mockMvc.perform(authed(get(PATH).param("type", "PURCHASE"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.list").isEmpty());
        mockMvc.perform(authed(get(PATH).param("type", "ACTIVITY_REWARD"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list").isEmpty());
        mockMvc.perform(authed(get(PATH).param("type", "MANUAL_ADJUSTMENT"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list").isEmpty());
    }

    @Test
    void gameRoundShowsBetWinAndBalances() throws Exception {
        long userId = openUser("utx-game");
        credit(userId, "SC", "10.00", "src-game", "idem-game");
        long betLedger = debit(userId, "SC", "2.00", "src-bet", "idem-bet");
        long winLedger = credit(userId, "SC", "5.00", "src-win", "idem-win");
        addGameOrders(userId, betLedger, winLedger);
        String token = issueToken(userId);
        mockMvc.perform(authed(get(PATH).param("type", "GAME"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].roundId").value("round-1"))
                .andExpect(jsonPath("$.data.list[0].betAmount").value("2.00"))
                .andExpect(jsonPath("$.data.list[0].winAmount").value("5.00"))
                .andExpect(jsonPath("$.data.list[0].balanceBefore").value("10.00"))
                .andExpect(jsonPath("$.data.list[0].balanceAfter").value("13.00"))
                .andExpect(jsonPath("$.data.list[0].gameCategory").value((Object) null));
        mockMvc.perform(authed(get(PATH).param("type", "GAME").param("gameCategory", "slots"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list").isEmpty());
    }

    @Test
    void zeroAmountGameLeavesBalancesNull() throws Exception {
        long userId = openUser("utx-zero-game");
        addZeroGame(userId);
        String token = issueToken(userId);
        mockMvc.perform(authed(get(PATH).param("type", "GAME"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].betAmount").value("0.00"))
                .andExpect(jsonPath("$.data.list[0].winAmount").value("0.00"))
                .andExpect(jsonPath("$.data.list[0].balanceBefore").value((Object) null))
                .andExpect(jsonPath("$.data.list[0].balanceAfter").value((Object) null));
    }

    @Test
    void missingHeaderAndWideWindowAreRejected() throws Exception {
        mockMvc.perform(get(PATH).header(ClientHeaders.APP_VERSION, "1.0.0").header(ClientHeaders.DEVICE_ID, "d1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.MISSING_CLIENT_HEADER.name()));
        long userId = openUser("utx-window");
        String token = issueToken(userId);
        mockMvc.perform(authed(
                        get(PATH).param("start", "2026-01-01T00:00:00Z").param("end", "2026-04-03T00:00:00Z"), token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authed(get(PATH).param("pageSize", "51"), token)).andExpect(status().isBadRequest());
    }

    private void addGameOrders(long userId, long betLedger, long winLedger) {
        InMemoryWalletQueryStore memory = (InMemoryWalletQueryStore) walletQueryStore;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        memory.addVendorOrder(order(userId, 11L, VendorTxAction.BET, 200L, betLedger, now.minusMinutes(2)));
        memory.addVendorOrder(order(userId, 12L, VendorTxAction.PAYOUT, 500L, winLedger, now.minusMinutes(1)));
    }

    private void addZeroGame(long userId) {
        InMemoryWalletQueryStore memory = (InMemoryWalletQueryStore) walletQueryStore;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        memory.addVendorOrder(order(userId, 21L, VendorTxAction.BET, 0L, null, now.minusMinutes(2)));
        memory.addVendorOrder(order(userId, 22L, VendorTxAction.PAYOUT, 0L, null, now.minusMinutes(1)));
    }

    private static VendorTxOrderRow order(
            long userId, long txId, VendorTxAction action, long amount, Long ledgerId, LocalDateTime createdAt) {
        VendorTxOrderRow row = new VendorTxOrderRow();
        row.setTxOrderId(txId);
        row.setUserId(userId);
        row.setGameId(7L);
        row.setVendorRoundId(ledgerId == null ? "round-zero" : "round-1");
        row.setAction(action.name());
        row.setCurrency("SC");
        row.setAmount(amount);
        row.setStatus(VendorTxStatus.SUCCESS.code());
        row.setWalletLedgerId(ledgerId);
        row.setCreatedAt(createdAt);
        return row;
    }

    private static void assertHidden(String body) {
        assertFalse(body.contains("idempotencyKey"));
        assertFalse(body.contains("idemKey"));
        assertFalse(body.contains("frozenAfter"));
        assertFalse(body.contains("lockedScBalance"));
        assertFalse(body.contains("internalFrozenSc"));
        assertFalse(body.contains("\"frozen\""));
    }

    private long credit(long userId, String currency, String amount, String sourceId, String idem) throws Exception {
        MvcResult result = mockMvc.perform(internal(post("/api/internal/wallet/credit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, currency, amount, sourceId, idem)))
                .andExpect(status().isOk())
                .andReturn();
        Number ledgerId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.ledger_id");
        return ledgerId.longValue();
    }

    private long debit(long userId, String currency, String amount, String sourceId, String idem) throws Exception {
        MvcResult result = mockMvc.perform(internal(post("/api/internal/wallet/debit"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditBody(userId, currency, amount, sourceId, idem)))
                .andExpect(status().isOk())
                .andReturn();
        Number ledgerId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.ledger_id");
        return ledgerId.longValue();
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
                .header(ClientHeaders.DEVICE_ID, "device-utx");
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }
}
