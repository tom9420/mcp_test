package com.gameapi.user.oauth;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gameapi.common.exception.ApiException;
import org.junit.jupiter.api.Test;

/** Facebook debug_token 归属校验负向用例。 */
class FacebookTokenInspectorTest {

    private static final String APP_ID = "facebook-app-1";

    @Test
    void ownedValidTokenPasses() {
        String body = "{\"data\":{\"app_id\":\"" + APP_ID + "\",\"is_valid\":true}}";
        assertDoesNotThrow(() -> FacebookTokenInspector.requireOwnedBody(body, APP_ID));
    }

    @Test
    void crossAppTokenIsRejected() {
        String body = "{\"data\":{\"app_id\":\"other-app\",\"is_valid\":true}}";
        assertThrows(ApiException.class, () -> FacebookTokenInspector.requireOwnedBody(body, APP_ID));
    }

    @Test
    void invalidTokenIsRejected() {
        String body = "{\"data\":{\"app_id\":\"" + APP_ID + "\",\"is_valid\":false}}";
        assertThrows(ApiException.class, () -> FacebookTokenInspector.requireOwnedBody(body, APP_ID));
    }
}
