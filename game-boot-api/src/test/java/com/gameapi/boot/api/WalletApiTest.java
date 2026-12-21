package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ClientHeaders;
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
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath(GC_BALANCE).value("0"))
                .andExpect(jsonPath("$.data.sc_balance").value("0.00"))
                .andExpect(jsonPath("$.data.locked_sc_balance").value("0.00"))
                .andReturn();
        assertEquals(200, result.getResponse().getStatus());
    }

    @Test
    void switchCurrencyDoesNotConvertBalances() throws Exception {
        long userId = createUser("wallet-user-2");
        openWallet(userId);
        String token = issueToken(userId);
        MvcResult switched = mockMvc.perform(client(post("/api/wallet/switch-currency"))
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currency\":\"SC\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.current_currency").value("SC"))
                .andExpect(jsonPath(GC_BALANCE).value("0"))
                .andExpect(jsonPath("$.data.sc_balance").value("0.00"))
                .andReturn();
        assertEquals(200, switched.getResponse().getStatus());
    }

    @Test
    void summaryFailureDoesNotReturnZeroBalances() throws Exception {
        long userId = createUser("wallet-user-3");
        openWallet(userId);
        String token = issueToken(userId);
        ((InMemoryWalletStore) walletStore).setFailReads(true);
        MvcResult result = mockMvc.perform(client(get("/api/wallet/summary"))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(ApiCodes.WALLET_SUMMARY_FAILED))
                .andExpect(jsonPath(GC_BALANCE).doesNotExist())
                .andReturn();
        assertEquals(500, result.getResponse().getStatus());
    }

    private long createUser(String loginName) throws Exception {
        MvcResult created = mockMvc.perform(post("/internal/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Number userId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.userId");
        return userId.longValue();
    }

    private void openWallet(long userId) throws Exception {
        mockMvc.perform(post("/internal/wallet/open")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(GC_BALANCE).value("0"));
    }

    private String issueToken(long userId) throws Exception {
        MvcResult issued = mockMvc.perform(post("/internal/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + ",\"ttlSeconds\":60}"))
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
}
