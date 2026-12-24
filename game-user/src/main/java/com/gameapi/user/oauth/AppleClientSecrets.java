package com.gameapi.user.oauth;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.constant.OauthEnvKeys;
import com.gameapi.user.service.OauthLoginFaults;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;

/** 按 Apple 规范签发短期 ES256 client_secret。 */
final class AppleClientSecrets {

    private static final String APPLE_AUD = "https://appleid.apple.com";

    private static final long SECRET_TTL_SECONDS = 300L;

    private static final int JOSE_COORD_BYTES = 32;

    private static final int JOSE_SIG_BYTES = 64;

    private static final int DER_LEN_OFFSET = 2;

    private static final int LONG_FORM_MASK = 0x80;

    private static final int LONG_FORM_LEN_MASK = 0x7F;

    private AppleClientSecrets() {
        // 禁止实例化。
    }

    /**
     * 用已配置的 Team ID、Key ID 与私钥签发 client_secret。
     *
     * @return ES256 JWT
     */
    static String issue() {
        String teamId = OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_TEAM_ID);
        String keyId = OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_KEY_ID);
        String clientId = OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_CLIENT_ID);
        String privateKey = OauthHttpSupport.requireEnv(OauthEnvKeys.APPLE_PRIVATE_KEY);
        Instant now = UtcTimes.now();
        String header = "{\"alg\":\"ES256\",\"kid\":\"" + keyId + "\"}";
        String payload = "{\"iss\":\""
                + teamId
                + "\",\"iat\":"
                + now.getEpochSecond()
                + ",\"exp\":"
                + now.plusSeconds(SECRET_TTL_SECONDS).getEpochSecond()
                + ",\"aud\":\""
                + APPLE_AUD
                + "\",\"sub\":\""
                + clientId
                + "\"}";
        String signingInput = encode(header) + "." + encode(payload);
        return signingInput + "." + sign(signingInput, privateKey);
    }

    private static String sign(String signingInput, String pem) {
        try {
            Signature signature = Signature.getInstance("SHA256withECDSA");
            signature.initSign(privateKey(pem));
            signature.update(signingInput.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(joseSignature(signature.sign()));
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            RuntimeException invalid = OauthLoginFaults.oauthInvalid();
            invalid.initCause(ex);
            throw invalid;
        }
    }

    private static ECPrivateKey privateKey(String pem) throws GeneralSecurityException {
        String normalized = pem.replace("\\n", "\n")
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] der = Base64.getDecoder().decode(normalized);
        return (ECPrivateKey) KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(der));
    }

    private static byte[] joseSignature(byte[] der) {
        int offset = DER_LEN_OFFSET;
        if ((der[1] & LONG_FORM_MASK) != 0) {
            offset += der[1] & LONG_FORM_LEN_MASK;
        }
        int rLen = der[offset + 1];
        int rStart = offset + DER_LEN_OFFSET;
        int sLen = der[rStart + rLen + 1];
        int sStart = rStart + rLen + DER_LEN_OFFSET;
        byte[] jose = new byte[JOSE_SIG_BYTES];
        copyCoord(der, rStart, rLen, jose, 0);
        copyCoord(der, sStart, sLen, jose, JOSE_COORD_BYTES);
        return jose;
    }

    private static void copyCoord(byte[] der, int start, int length, byte[] dest, int destOffset) {
        int src = start;
        int len = length;
        if (len > JOSE_COORD_BYTES) {
            src += len - JOSE_COORD_BYTES;
            len = JOSE_COORD_BYTES;
        }
        System.arraycopy(der, src, dest, destOffset + JOSE_COORD_BYTES - len, len);
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
