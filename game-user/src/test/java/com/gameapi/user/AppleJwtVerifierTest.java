package com.gameapi.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gameapi.common.exception.ApiException;
import com.gameapi.user.oauth.AppleJwtVerifier;
import com.gameapi.user.oauth.OauthHttpSupport;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Apple identity token 验签与声明负向用例。 */
class AppleJwtVerifierTest {

    private static final String CLIENT_ID = "com.gameapi.ios";

    private static final String KID = "apple-test-kid";

    private static final int RSA_BITS = 2048;

    private static final long VALID_TTL_SECONDS = 300L;

    private static final long EXPIRED_SECONDS = 120L;

    private KeyPair keyPair;
    private AppleJwtVerifier verifier;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(RSA_BITS);
        keyPair = generator.generateKeyPair();
        verifier = new AppleJwtVerifier(new OauthHttpSupport());
        verifier.loadJwks(jwks((RSAPublicKey) keyPair.getPublic()));
    }

    @Test
    void validTokenReturnsSubject() throws Exception {
        String token = sign(
                "RS256", CLIENT_ID, Instant.now().plusSeconds(VALID_TTL_SECONDS).getEpochSecond(), keyPair);
        assertEquals("apple-sub-1", verifier.verify(token, CLIENT_ID).getProviderUserId());
    }

    @Test
    void algNoneIsRejected() {
        String header = encode("{\"alg\":\"none\",\"kid\":\"" + KID + "\"}");
        String payload = encode(
                payload(CLIENT_ID, Instant.now().plusSeconds(VALID_TTL_SECONDS).getEpochSecond()));
        assertThrows(ApiException.class, () -> verifier.verify(header + "." + payload + ".sig", CLIENT_ID));
    }

    @Test
    void forgedSignatureIsRejected() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(RSA_BITS);
        KeyPair other = generator.generateKeyPair();
        String token = sign("RS256", CLIENT_ID, Instant.now().plusSeconds(300).getEpochSecond(), other);
        assertThrows(ApiException.class, () -> verifier.verify(token, CLIENT_ID));
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        String token = sign(
                "RS256", CLIENT_ID, Instant.now().minusSeconds(EXPIRED_SECONDS).getEpochSecond(), keyPair);
        assertThrows(ApiException.class, () -> verifier.verify(token, CLIENT_ID));
    }

    @Test
    void wrongIssuerIsRejected() throws Exception {
        String header = encode("{\"alg\":\"RS256\",\"kid\":\"" + KID + "\"}");
        String payload = encode("{\"iss\":\"https://evil.example\",\"aud\":\""
                + CLIENT_ID
                + "\",\"sub\":\"apple-sub-1\",\"exp\":"
                + Instant.now().plusSeconds(VALID_TTL_SECONDS).getEpochSecond()
                + "}");
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(keyPair.getPrivate());
        signature.update((header + "." + payload).getBytes(StandardCharsets.US_ASCII));
        String sig = Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
        assertThrows(ApiException.class, () -> verifier.verify(header + "." + payload + "." + sig, CLIENT_ID));
    }

    @Test
    void wrongAudienceIsRejected() throws Exception {
        String token = sign(
                "RS256",
                "other-client",
                Instant.now().plusSeconds(VALID_TTL_SECONDS).getEpochSecond(),
                keyPair);
        assertThrows(ApiException.class, () -> verifier.verify(token, CLIENT_ID));
    }

    private static String sign(String alg, String audience, long exp, KeyPair pair) throws Exception {
        String header = encode("{\"alg\":\"" + alg + "\",\"kid\":\"" + KID + "\"}");
        String payload = encode(payload(audience, exp));
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(pair.getPrivate());
        signature.update((header + "." + payload).getBytes(StandardCharsets.US_ASCII));
        String sig = Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
        return header + "." + payload + "." + sig;
    }

    private static String payload(String audience, long exp) {
        return "{\"iss\":\"https://appleid.apple.com\",\"aud\":\""
                + audience
                + "\",\"sub\":\"apple-sub-1\",\"exp\":"
                + exp
                + "}";
    }

    private static String jwks(RSAPublicKey key) {
        String n = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(unsigned(key.getModulus().toByteArray()));
        String e = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(unsigned(key.getPublicExponent().toByteArray()));
        return "{\"keys\":[{\"kty\":\"RSA\",\"kid\":\"" + KID + "\",\"n\":\"" + n + "\",\"e\":\"" + e + "\"}]}";
    }

    private static byte[] unsigned(byte[] value) {
        if (value.length > 1 && value[0] == 0) {
            byte[] trimmed = new byte[value.length - 1];
            System.arraycopy(value, 1, trimmed, 0, trimmed.length);
            return trimmed;
        }
        return value;
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
