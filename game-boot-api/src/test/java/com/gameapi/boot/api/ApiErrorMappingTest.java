package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.AuthHeaders;
import com.gameapi.common.constant.ClientHeaders;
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

/** 4xx 错误映射验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiErrorMappingTest {

    private static final String INTERNAL_TOKEN = "test-internal-token";

    private static final String INTERNAL_USERS = "/internal/users";

    private static final String INTERNAL_TOKEN_PATH = "/internal/auth/token";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void illegalJsonReturnsBadRequest() throws Exception {
        MvcResult result = mockMvc.perform(internal(post(INTERNAL_USERS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{loginName:"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BAD_REQUEST.name()))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    @Test
    void nonNumericUserIdReturnsBadRequest() throws Exception {
        MvcResult result = mockMvc.perform(internal(post(INTERNAL_TOKEN_PATH))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BAD_REQUEST.name()))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    @Test
    void duplicateLoginNameReturnsConflict() throws Exception {
        String loginName = "duplicate-login-user";
        mockMvc.perform(internal(post(INTERNAL_USERS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isOk());
        MvcResult conflict = mockMvc.perform(internal(post(INTERNAL_USERS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"" + loginName + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ApiCodes.CONFLICT.name()))
                .andReturn();
        assertEquals(HttpStatus.CONFLICT.value(), conflict.getResponse().getStatus());
    }

    @Test
    void missingRouteReturnsNotFound() throws Exception {
        MvcResult result = mockMvc.perform(get("/no-such-route"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ApiCodes.NOT_FOUND.name()))
                .andReturn();
        assertEquals(HttpStatus.NOT_FOUND.value(), result.getResponse().getStatus());
    }

    @Test
    void unsupportedMethodReturnsMethodNotAllowed() throws Exception {
        MvcResult result = mockMvc.perform(internal(get(INTERNAL_USERS)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value(ApiCodes.METHOD_NOT_ALLOWED.name()))
                .andReturn();
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED.value(), result.getResponse().getStatus());
    }

    @Test
    void unsupportedMediaTypeReturnsUnsupportedMediaType() throws Exception {
        MvcResult result = mockMvc.perform(internal(post(INTERNAL_USERS))
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("loginName=plain-text-user"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value(ApiCodes.UNSUPPORTED_MEDIA_TYPE.name()))
                .andReturn();
        assertEquals(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(), result.getResponse().getStatus());
    }

    @Test
    void malformedBearerTokenReturnsUnauthorized() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/session")
                        .header(ClientHeaders.PLATFORM, "h5")
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, "device-1")
                        .header(AuthHeaders.AUTHORIZATION, AuthHeaders.BEARER_PREFIX + "not-a-valid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ApiCodes.UNAUTHORIZED.name()))
                .andReturn();
        assertEquals(HttpStatus.UNAUTHORIZED.value(), result.getResponse().getStatus());
    }

    @Test
    void nonPositiveTtlReturnsBadRequest() throws Exception {
        MvcResult created = mockMvc.perform(internal(post(INTERNAL_USERS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginName\":\"ttl-check-user\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String body = created.getResponse().getContentAsString();
        String userId = body.replaceAll(".*\"userId\":(\\d+).*", "$1");
        MvcResult result = mockMvc.perform(internal(post(INTERNAL_TOKEN_PATH))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + ",\"ttlSeconds\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ApiCodes.BAD_REQUEST.name()))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("ttlSeconds")))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder builder) {
        return builder.header(AuthHeaders.INTERNAL_TOKEN, INTERNAL_TOKEN);
    }
}
