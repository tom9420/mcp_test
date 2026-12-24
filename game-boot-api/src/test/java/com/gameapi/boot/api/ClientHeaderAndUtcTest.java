package com.gameapi.boot.api;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gameapi.common.constant.ClientHeaders;
import com.gameapi.common.enums.ApiCodes;
import com.gameapi.common.enums.ApiMessages;
import com.gameapi.user.constant.LoginLimits;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 客户端头与 UTC+0 时钟验收。 */
@SpringBootTest
@AutoConfigureMockMvc
class ClientHeaderAndUtcTest {

    private static final String TIME_PATH = "/api/system/time";

    private static final String CODE_PATH = "$.code";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void missingPlatformHeaderIsRejected() throws Exception {
        MvcResult result = mockMvc.perform(get(TIME_PATH)
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, "device-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE_PATH, is(ApiCodes.MISSING_CLIENT_HEADER.name())))
                .andExpect(jsonPath("$.serverTime", endsWith("Z")))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    @Test
    void missingVersionHeaderIsRejected() throws Exception {
        MvcResult result = mockMvc.perform(
                        get(TIME_PATH).header(ClientHeaders.PLATFORM, "h5").header(ClientHeaders.DEVICE_ID, "device-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE_PATH, is(ApiCodes.MISSING_CLIENT_HEADER.name())))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    @Test
    void missingDeviceHeaderIsRejected() throws Exception {
        MvcResult result = mockMvc.perform(get(TIME_PATH)
                        .header(ClientHeaders.PLATFORM, "android")
                        .header(ClientHeaders.APP_VERSION, "1.0.0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE_PATH, is(ApiCodes.MISSING_CLIENT_HEADER.name())))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    @Test
    void unknownPlatformIsRejected() throws Exception {
        MvcResult result = mockMvc.perform(clientHeaders(get(TIME_PATH), "web"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE_PATH, is(ApiCodes.INVALID_PLATFORM.name())))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    @Test
    void allowedPlatformsReturnUtcTime() throws Exception {
        MvcResult result = mockMvc.perform(clientHeaders(get(TIME_PATH), "h5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CODE_PATH, is(ApiCodes.OK.name())))
                .andExpect(jsonPath("$.data.timezone", is(ApiMessages.TIMEZONE_UTC0.text())))
                .andExpect(jsonPath("$.data.serverTime", endsWith("Z")))
                .andExpect(jsonPath("$.serverTime", endsWith("Z")))
                .andReturn();
        assertEquals(HttpStatus.OK.value(), result.getResponse().getStatus());
    }

    @Test
    void androidPlatformIsAccepted() throws Exception {
        MvcResult result = mockMvc.perform(clientHeaders(get(TIME_PATH), "android"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(HttpStatus.OK.value(), result.getResponse().getStatus());
    }

    @Test
    void iosPlatformIsAccepted() throws Exception {
        MvcResult result = mockMvc.perform(clientHeaders(get(TIME_PATH), "ios"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(HttpStatus.OK.value(), result.getResponse().getStatus());
    }

    @Test
    void overlongDeviceIdIsRejected() throws Exception {
        String deviceId = "d".repeat(LoginLimits.DEVICE_ID_MAX_LENGTH + 1);
        MvcResult result = mockMvc.perform(get(TIME_PATH)
                        .header(ClientHeaders.PLATFORM, "h5")
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, deviceId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE_PATH, is(ApiCodes.BAD_REQUEST.name())))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    @Test
    void overlongPlatformIsRejected() throws Exception {
        String platform = "p".repeat(LoginLimits.PLATFORM_MAX_LENGTH + 1);
        MvcResult result = mockMvc.perform(get(TIME_PATH)
                        .header(ClientHeaders.PLATFORM, platform)
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, "device-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE_PATH, is(ApiCodes.BAD_REQUEST.name())))
                .andReturn();
        assertEquals(HttpStatus.BAD_REQUEST.value(), result.getResponse().getStatus());
    }

    @Test
    void maxLengthDeviceIdIsAccepted() throws Exception {
        String deviceId = "d".repeat(LoginLimits.DEVICE_ID_MAX_LENGTH);
        MvcResult result = mockMvc.perform(get(TIME_PATH)
                        .header(ClientHeaders.PLATFORM, "h5")
                        .header(ClientHeaders.APP_VERSION, "1.0.0")
                        .header(ClientHeaders.DEVICE_ID, deviceId))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(HttpStatus.OK.value(), result.getResponse().getStatus());
    }

    @Test
    void actuatorHealthDoesNotRequireClientHeaders() throws Exception {
        MvcResult result = mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(HttpStatus.OK.value(), result.getResponse().getStatus());
    }

    private static MockHttpServletRequestBuilder clientHeaders(MockHttpServletRequestBuilder builder, String platform) {
        return builder.header(ClientHeaders.PLATFORM, platform)
                .header(ClientHeaders.APP_VERSION, "1.0.0")
                .header(ClientHeaders.DEVICE_ID, "device-1");
    }
}
