package com.gameapi.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import org.junit.jupiter.api.Test;

class AccessTokenServiceTest {

    private final AccessTokenService tokens = new AccessTokenService("unit-test-secret", 60L);

    @Test
    void issuedTokenValidates() {
        String token = tokens.issue(42L);
        assertEquals(42L, tokens.validate(token));
    }

    @Test
    void expiredTokenThrows() {
        String token = tokens.issue(42L, -1L);
        assertThrows(ApiException.class, () -> tokens.validate(token));
    }

    @Test
    void expiredTokenUsesExpiredCode() {
        String token = tokens.issue(42L, -1L);
        try {
            tokens.validate(token);
        } catch (ApiException ex) {
            assertEquals(ApiCodes.TOKEN_EXPIRED, ex.getCode());
            return;
        }
        throw new AssertionError("expected expired token");
    }
}
