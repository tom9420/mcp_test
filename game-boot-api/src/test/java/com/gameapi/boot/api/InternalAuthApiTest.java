package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.AuthHeaders;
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

    /** INTERNAL_TOKEN。 */
    private static final String INTERNAL_TOKEN = "test-internal-token";

    /** WRONG_TOKEN。 */
    private static final String WRONG_TOKEN = "wrong-internal-token";

    /** INTERNAL_USERS。 */
    private static final String INTERNAL_USERS = "/internal/users";

    /** ENCODED_INTERNAL_USERS。 */
    private static final String ENCODED_INTERNAL_USERS = "/%69nternal/users";

    /** SEMICOLON_INTERNAL_USERS。 */
    private static final String SEMICOLON_INTERNAL_USERS = "/internal;/users";

    /** DOUBLE_SLASH_INTERNAL_USERS。 */
    private static final String DOUBLE_SLASH_INTERNAL_USERS = "//internal/users";

    /** mockMvc。 */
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
}
