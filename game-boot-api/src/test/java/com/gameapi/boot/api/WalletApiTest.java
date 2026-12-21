package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.AuthHeaders;
import com.gameapi.common.ClientHeaders;
import com.gameapi.common.HttpStatuses;
import com.gameapi.common.WalletCurrencies;
import com.gameapi.wallet.InMemoryWalletStore;
import com.gameapi.wallet.WalletStore;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class WalletApiTest {

    private static final String GC_BALANCE = "$.data.gc_balance";
    private static final String INTERNAL_TOKEN = "test-internal-token";
    private static final long TOKEN_TTL_SECONDS = 60L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WalletStore walletStore;

    @AfterEach
    void resetFailFlag() {
        if (walletStore instanceof InMemoryWalletStore memory) {
            memory.setFailReads(false);
        }
    }

    @Test
    void newUserBalancesAreZero() throws Exception {
        long userId = createUser("wallet-user-1");
        openWallet(userId);
        String token = issueToken(userId);
        MvcResult result = mockMvc.perform(client(get("/api/wallet/summary"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath(GC_BALANCE).value("0"))
                .andExpect(jsonPath("$.data.sc_balance").value("0.00"))
                .andExpect(jsonPath("$.data.locked_sc_balance").value("0.00"))
                .andReturn();
        assertEquals(HttpStatuses.OK, result.getResponse().getStatus());
    }

    @Test
    void switchCurrencyDoesNotConvertBalances() throws Exception {
        long userId = createUser("wallet-user-2");
        openWallet(userId);
        String token = issueToken(userId);
        MvcResult switched = mockMvc.perform(client(post("/api/wallet/switch-currency"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"SC\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.current_currency").value(WalletCurrencies.SC))
                .andExpect(jsonPath(GC_BALANCE).value("0"))
                .andExpect(jsonPath("$.data.sc_balance").value("0.00"))
                .andReturn();
        assertEquals(HttpStatuses.OK, switched.getResponse().getStatus());
    }

    @Test
    void summaryFailureDoesNotReturnZeroBalances() throws Exception {
        long userId = createUser("wallet-user-3");
        openWallet(userId);
        String token = issueToken(userId);
        ((InMemoryWalletStore) walletStore).setFailReads(true);
        MvcResult result = mockMvc.perform(client(get("/api/wallet/summary"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_SUMMARY_FAILED))
                .andExpect(jsonPath(GC_BALANCE).doesNotExist())
                .andReturn();
        assertEquals(HttpStatuses.INTERNAL_ERROR, result.getResponse().getStatus());
    }

    @Test
    void summaryDoesNotOpenMissingWallet() throws Exception {
        long userId = createUser("wallet-user-4");
        String token = issueToken(userId);
        MvcResult missing = mockMvc.perform(client(get("/api/wallet/summary"))
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_SUMMARY_FAILED))
                .andExpect(jsonPath(GC_BALANCE).doesNotExist())
                .andReturn();
        assertEquals(HttpStatuses.INTERNAL_ERROR, missing.getResponse().getStatus());
        mockMvc.perform(internal(post("/internal/wallet/open"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(GC_BALANCE).value("0"));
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

    private void openWallet(long userId) throws Exception {
        mockMvc.perform(internal(post("/internal/wallet/open"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(GC_BALANCE).value("0"));
    }

    private String issueToken(long userId) throws Exception {
        MvcResult issued = mockMvc.perform(internal(post("/internal/auth/token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + ",\"ttlSeconds\":" + TOKEN_TTL_SECONDS + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(issued.getResponse().getContentAsString(), "$.data.token");
    }

    private static MockHttpServletRequestBuilder client(MockHttpServletRequestBuilder builder) {
        return builder
                .header(ClientHeaders.PLATFORM, "android")
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, "device-1");
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }
}
