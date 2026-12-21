package com.gameapi.user;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 密码慢哈希验收。 */
class PasswordHasherTest {

    /** PASSWORD。 */
    private static final String PASSWORD = "Secret123";

    /** 被测哈希器。 */
    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void encodedValueIsArgon2id() {
        assertTrue(hasher.isSlowHash(hasher.hash(PASSWORD)));
    }

    @Test
    void encodedValueIsNotPlaintext() {
        assertNotEquals(PASSWORD, hasher.hash(PASSWORD));
    }

    @Test
    void matchingPasswordSucceeds() {
        String encoded = hasher.hash(PASSWORD);
        assertTrue(hasher.matches(PASSWORD, encoded));
    }

    @Test
    void wrongPasswordFails() {
        String encoded = hasher.hash(PASSWORD);
        assertFalse(hasher.matches("wrong", encoded));
    }
}
