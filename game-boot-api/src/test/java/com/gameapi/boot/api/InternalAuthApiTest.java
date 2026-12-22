package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.enums.ApiCodes;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** 内部接口鉴权与路径绕过验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class InternalAuthApiTest {

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String WRONG_TOKEN = "wrong-internal-token";

    private static final String INTERNAL_USERS = "/internal/users";

    private static final String ENCODED_INTERNAL_USERS = "/%69nternal/users";

    private static final String SEMICOLON_INTERNAL_USERS = "/internal;/users";

    private static final String DOUBLE_SLASH_INTERNAL_USERS = "//internal/users";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void missingTokenOnInternalUsersIsUnauthorizedAndDoesNotCreateUser() throws Exception {
        assertUnauthorizedAndNotCreated(INTERNAL_USERS, null, "auth-missing-token-user");
    }

    @Test
    void wrongTokenOnInternalUsersIsUnauthorizedAndDoesNotCreateUser() throws Exception {
        assertUnauthorizedAndNotCreated(INTERNAL_USERS, WRONG_TOKEN, "auth-wrong-token-user");
    }

    @Test
    void missingTokenOnEncodedInternalUsersIsUnauthorizedAndDoesNotCreateUser() throws Exception {
        assertUnauthorizedAndNotCreated(ENCODED_INTERNAL_USERS, null, "auth-encoded-path-user");
    }

    @Test
    void missingTokenOnSemicolonInternalUsersIsUnauthorizedAndDoesNotCreateUser() throws Exception {
        assertUnauthorizedAndNotCreated(SEMICOLON_INTERNAL_USERS, null, "auth-semicolon-path-user");
    }

    @Test
    void missingTokenOnDoubleSlashInternalUsersIsUnauthorizedAndDoesNotCreateUser() throws Exception {
        assertUnauthorizedAndNotCreated(DOUBLE_SLASH_INTERNAL_USERS, null, "auth-double-slash-path-user");
    }

    @Test
    void missingTokenOnApiInternalCreditIsUnauthorized() throws Exception {
        assertUnauthorizedCredit("/api/internal/wallet/credit");
    }

    @Test
    void missingTokenOnEncodedApiInternalCreditIsUnauthorized() throws Exception {
        assertUnauthorizedCredit("/%61pi/internal/wallet/credit");
    }

    @Test
    void missingTokenOnSemicolonApiInternalCreditIsUnauthorized() throws Exception {
        assertUnauthorizedCredit("/api;/internal/wallet/credit");
    }

    @Test
    void missingTokenOnDoubleSlashApiInternalCreditIsUnauthorized() throws Exception {
        assertUnauthorizedCredit("//api/internal/wallet/credit");
    }

    private void assertUnauthorizedAndNotCreated(String rawPath, String token, String loginName) throws Exception {
        MockHttpServletRequestBuilder builder = post(INTERNAL_USERS)
                .with(rawRequestUri(rawPath))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginName\":\"" + loginName + "\"}");
        if (token != null) {
            builder.header(AuthHeaders.INTERNAL_TOKEN, token);
        }
        MvcResult rejected = mockMvc.perform(builder)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.UNAUTHORIZED.name()))
                .andReturn();
        assertEquals(HttpStatus.UNAUTHORIZED.value(), rejected.getResponse().getStatus());
        assertEquals(rawPath, rejected.getRequest().getRequestURI());

        mockMvc.perform(internalCreate(loginName))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ApiCodes.OK.name()));
    }

    private static RequestPostProcessor rawRequestUri(String rawPath) {
        return request -> {
            request.setRequestURI(rawPath);
            return request;
        };
    }

    private static MockHttpServletRequestBuilder internalCreate(String loginName) {
        return post(INTERNAL_USERS)
                .header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginName\":\"" + loginName + "\"}");
    }

    private void assertUnauthorizedCredit(String rawPath) throws Exception {
        mockMvc.perform(
                        post("/api/internal/wallet/credit")
                                .with(rawRequestUri(rawPath))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"user_id\":1,\"currency\":\"GC\",\"amount\":1,\"source_id\":\"s\",\"idempotency_key\":\"k\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.UNAUTHORIZED.name()));
    }
}
