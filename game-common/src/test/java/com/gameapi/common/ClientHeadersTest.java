package com.gameapi.common;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gameapi.common.constant.ClientHeaders;
import org.junit.jupiter.api.Test;

/** 客户端平台白名单验收。 */
class ClientHeadersTest {

    @Test
    void acceptsH5() {
        assertTrue(ClientHeaders.isAllowedPlatform("h5"));
    }

    @Test
    void acceptsAndroid() {
        assertTrue(ClientHeaders.isAllowedPlatform("android"));
    }

    @Test
    void acceptsIos() {
        assertTrue(ClientHeaders.isAllowedPlatform("ios"));
    }

    @Test
    void acceptsUppercaseH5() {
        assertTrue(ClientHeaders.isAllowedPlatform("H5"));
    }

    @Test
    void rejectsWeb() {
        assertFalse(ClientHeaders.isAllowedPlatform("web"));
    }

    @Test
    void rejectsWindows() {
        assertFalse(ClientHeaders.isAllowedPlatform("windows"));
    }

    @Test
    void rejectsBlank() {
        assertFalse(ClientHeaders.isAllowedPlatform(""));
    }

    @Test
    void rejectsNull() {
        assertFalse(ClientHeaders.isAllowedPlatform(null));
    }
}
