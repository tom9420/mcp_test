package com.gameapi.user.oauth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Jackson JSON 字段读取。 */
class OauthJsonSupportTest {

    @Test
    void readsTopLevelAndNestedFields() {
        String json =
                "{\"data\":{\"user\":{\"open_id\":\"tt-1\"},\"app_id\":123,\"is_valid\":true},\"email\":\"a@b.c\"}";
        assertEquals("tt-1", OauthJsonSupport.text(json, "open_id"));
        assertEquals("123", OauthJsonSupport.scalar(json, "app_id"));
        assertTrue(OauthJsonSupport.flag(json, "is_valid"));
        assertEquals("a@b.c", OauthHttpSupport.jsonString(json, "email"));
    }

    @Test
    void escapedQuotesStayInsideString() {
        String json = "{\"sub\":\"apple\\\"sub\"}";
        assertEquals("apple\"sub", OauthJsonSupport.text(json, "sub"));
    }

    @Test
    void malformedJsonReturnsEmpty() {
        assertNull(OauthJsonSupport.text("{", "sub"));
        assertFalse(OauthJsonSupport.flag("{", "is_valid"));
        assertNull(OauthJsonSupport.number("{\"exp\":\"x\"}", "exp"));
    }

    @Test
    void readsNumericExpiry() {
        assertEquals(1700000000L, OauthJsonSupport.number("{\"exp\":1700000000}", "exp"));
    }
}
