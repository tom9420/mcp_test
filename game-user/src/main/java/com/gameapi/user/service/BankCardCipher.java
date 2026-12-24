package com.gameapi.user.service;

import com.gameapi.user.constant.BankCardLimits;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** 银行卡敏感字段 AES-256-GCM 加解密。 */
public final class BankCardCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private static final String KEY_ALG = "AES";

    private final SecretKeySpec key;

    private final SecureRandom random = new SecureRandom();

    /**
     * 使用 32 字节密钥构造。
     *
     * @param keyBytes AES-256 密钥
     */
    public BankCardCipher(byte[] keyBytes) {
        if (keyBytes == null || keyBytes.length != BankCardLimits.AES_KEY_LENGTH) {
            throw new IllegalArgumentException("bank card aes key must be 32 bytes");
        }
        this.key = new SecretKeySpec(keyBytes, KEY_ALG);
    }

    /**
     * 加密明文。
     *
     * @param plain 明文
     * @return 带版本前缀的密文
     */
    public String encrypt(String plain) {
        try {
            byte[] iv = new byte[BankCardLimits.GCM_IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(BankCardLimits.GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + encrypted.length);
            buffer.put(iv);
            buffer.put(encrypted);
            return BankCardLimits.CIPHER_VERSION_PREFIX + Base64.getEncoder().encodeToString(buffer.array());
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("bank card encrypt failed", ex);
        }
    }

    /**
     * 解密密文。仅供后续出款任务使用，C 端查询不得调用。
     *
     * @param packed 带版本前缀的密文
     * @return 明文
     */
    public String decrypt(String packed) {
        if (packed == null || !packed.startsWith(BankCardLimits.CIPHER_VERSION_PREFIX)) {
            throw new IllegalArgumentException("bank card cipher version is invalid");
        }
        try {
            byte[] raw = Base64.getDecoder().decode(packed.substring(BankCardLimits.CIPHER_VERSION_PREFIX.length()));
            ByteBuffer buffer = ByteBuffer.wrap(raw);
            byte[] iv = new byte[BankCardLimits.GCM_IV_LENGTH];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(BankCardLimits.GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("bank card decrypt failed", ex);
        }
    }
}
