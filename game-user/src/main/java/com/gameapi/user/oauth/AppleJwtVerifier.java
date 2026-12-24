package com.gameapi.user.oauth;

import com.gameapi.common.util.UtcTimes;
import com.gameapi.user.model.dto.OauthIdentityDTO;
import com.gameapi.user.service.OauthLoginFaults;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;

/** 校验 Apple identity token 的签名与标准声明。 */
public final class AppleJwtVerifier {

    static final String APPLE_JWKS = "https://appleid.apple.com/auth/keys";

    private static final long JWKS_TTL_SECONDS = 3600L;

    private static final long REFRESH_COOLDOWN_SECONDS = 30L;

    private final OauthHttpSupport httpSupport;
    private final AppleJwkSet jwkSet = new AppleJwkSet();
    private Instant loadedAt = Instant.EPOCH;
    private Instant lastRefreshAt = Instant.EPOCH;

    /**
     * 构造 Apple 验签器。
     *
     * @param httpSupport 出站 HTTP
     */
    public AppleJwtVerifier(OauthHttpSupport httpSupport) {
        this.httpSupport = httpSupport;
    }

    /**
     * 用给定 JWKS 预热缓存，供单测注入本地公钥。
     *
     * @param jwksJson JWKS 文本
     */
    public void loadJwks(String jwksJson) {
        jwkSet.replace(jwksJson);
        loadedAt = UtcTimes.now();
        lastRefreshAt = loadedAt;
    }

    /**
     * 验签并取出平台用户 ID。
     *
     * @param idToken Apple identity token
     * @param clientId 已配置的客户端 ID
     * @return 平台身份
     */
    public OauthIdentityDTO verify(String idToken, String clientId) {
        String[] parts = AppleJwtCodec.split(idToken);
        String header = AppleJwtCodec.decode(parts[0]);
        AppleJwtClaims.requireAlg(header);
        RSAPublicKey key = resolveKey(OauthJsonSupport.text(header, "kid"));
        verifySignature(parts, key);
        String payload = AppleJwtCodec.decode(parts[1]);
        String subject = AppleJwtClaims.requireSubject(payload, clientId);
        return OauthIdentityDTO.builder()
                .providerUserId(subject)
                .email(OauthProviderSupport.verifiedEmail(payload))
                .build();
    }

    private RSAPublicKey resolveKey(String kid) {
        if (kid == null || kid.isBlank()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        RSAPublicKey cached = cachedKey(kid);
        if (cached != null) {
            return cached;
        }
        refreshJwks(true);
        RSAPublicKey loaded = jwkSet.find(kid);
        if (loaded == null) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return loaded;
    }

    private synchronized RSAPublicKey cachedKey(String kid) {
        if (expired()) {
            refreshJwks(false);
        }
        return jwkSet.find(kid);
    }

    private synchronized void refreshJwks(boolean unknownKid) {
        Instant now = UtcTimes.now();
        if (unknownKid && coolingDown(now) && !expired()) {
            return;
        }
        jwkSet.replace(httpSupport.get(APPLE_JWKS));
        loadedAt = now;
        lastRefreshAt = now;
    }

    private boolean coolingDown(Instant now) {
        return lastRefreshAt.plusSeconds(REFRESH_COOLDOWN_SECONDS).isAfter(now);
    }

    private boolean expired() {
        return loadedAt.plusSeconds(JWKS_TTL_SECONDS).isBefore(UtcTimes.now());
    }

    private static void verifySignature(String[] parts, RSAPublicKey key) {
        try {
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(key);
            signature.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            byte[] signed = Base64.getUrlDecoder().decode(parts[AppleJwtCodec.SIG_INDEX]);
            if (!signature.verify(signed)) {
                throw OauthLoginFaults.oauthInvalid();
            }
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            RuntimeException invalid = OauthLoginFaults.oauthInvalid();
            invalid.initCause(ex);
            throw invalid;
        }
    }
}
