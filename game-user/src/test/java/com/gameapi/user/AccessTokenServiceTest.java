package com.gameapi.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gameapi.common.ApiCodes;
import com.gameapi.common.ApiException;
import org.junit.jupiter.api.Test;

/** 访问 Token 签发与过期校验。 */
class AccessTokenServiceTest {

    /** DEFAULT_TTL_SECONDS。 */
    private static final long DEFAULT_TTL_SECONDS = 60L;

    /** EXPIRED_TTL_SECONDS。 */
    private static final long EXPIRED_TTL_SECONDS = -1L;

    /** SAMPLE_USER_ID。 */
    private static final long SAMPLE_USER_ID = 42L;

    /** 被测 Token 服务。 */
    private final AccessTokenService tokens = new AccessTokenService("unit-test-secret", DEFAULT_TTL_SECONDS);

    @Test
    void issuedTokenValidates() {
        String token = tokens.issue(SAMPLE_USER_ID);
        assertEquals(SAMPLE_USER_ID, tokens.validate(token));
    }

    @Test
    void expiredTokenThrows() {
        String token = tokens.issue(SAMPLE_USER_ID, EXPIRED_TTL_SECONDS);
        assertThrows(ApiException.class, () -> tokens.validate(token));
    }

    @Test
    void expiredTokenUsesExpiredCode() {
        String token = tokens.issue(SAMPLE_USER_ID, EXPIRED_TTL_SECONDS);
        try {
            tokens.validate(token);
        } catch (ApiException ex) {
            assertEquals(ApiCodes.TOKEN_EXPIRED, ex.getCode());
            return;
        }
        throw new AssertionError("expected expired token");
    }
}
