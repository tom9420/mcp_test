package com.gameapi.user.oauth;

import com.gameapi.user.service.OauthLoginFaults;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import tools.jackson.databind.JsonNode;

/** Apple JWKS 的有界公钥缓存。 */
final class AppleJwkSet {

    static final int MAX_KEYS = 8;

    private static final int POSITIVE_SIGN = 1;

    private static final String KEYS_FIELD = "keys";

    private static final String KID_FIELD = "kid";

    private static final String MODULUS_FIELD = "n";

    private static final String EXPONENT_FIELD = "e";

    private final String[] kids = new String[MAX_KEYS];
    private final RSAPublicKey[] keys = new RSAPublicKey[MAX_KEYS];
    private int size;

    /**
     * 用 JWKS JSON 重建缓存。超出上限的密钥丢弃。
     *
     * @param jwksJson JWKS 文本
     */
    synchronized void replace(String jwksJson) {
        size = 0;
        JsonNode root = OauthJsonSupport.tree(jwksJson);
        JsonNode keyNodes = keysNode(root);
        for (JsonNode keyNode : keyNodes) {
            if (size >= MAX_KEYS) {
                break;
            }
            putKey(keyNode);
        }
        if (size == 0) {
            throw OauthLoginFaults.oauthInvalid();
        }
    }

    /**
     * 按 kid 取公钥。
     *
     * @param kid 密钥 ID
     * @return 公钥，未命中返回 null
     */
    synchronized RSAPublicKey find(String kid) {
        if (kid == null) {
            return null;
        }
        for (int i = 0; i < size; i++) {
            if (kid.equals(kids[i])) {
                return keys[i];
            }
        }
        return null;
    }

    private void putKey(JsonNode keyNode) {
        if (keyNode == null || !keyNode.isObject()) {
            return;
        }
        String kid = text(keyNode, KID_FIELD);
        String modulus = text(keyNode, MODULUS_FIELD);
        String exponent = text(keyNode, EXPONENT_FIELD);
        if (kid == null || modulus == null || exponent == null) {
            return;
        }
        kids[size] = kid;
        keys[size] = rsaKey(modulus, exponent);
        size++;
    }

    private static JsonNode keysNode(JsonNode root) {
        if (root == null || !root.isObject()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        JsonNode keyNodes = root.get(KEYS_FIELD);
        if (keyNodes == null || !keyNodes.isArray()) {
            throw OauthLoginFaults.oauthInvalid();
        }
        return keyNodes;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            return null;
        }
        return value.asString();
    }

    private static RSAPublicKey rsaKey(String modulus, String exponent) {
        try {
            byte[] n = Base64.getUrlDecoder().decode(modulus);
            byte[] e = Base64.getUrlDecoder().decode(exponent);
            RSAPublicKeySpec spec =
                    new RSAPublicKeySpec(new BigInteger(POSITIVE_SIGN, n), new BigInteger(POSITIVE_SIGN, e));
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            RuntimeException invalid = OauthLoginFaults.oauthInvalid();
            invalid.initCause(ex);
            throw invalid;
        }
    }
}
