package com.gameapi.user;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

/** Argon2id 慢哈希。明文密码不会落库。 */
public final class PasswordHasher {

    /** 算法标识。 */
    public static final String ALGO = "argon2id";

    /** SALT_BYTES。 */
    private static final int SALT_BYTES = 16;

    /** HASH_BYTES。 */
    private static final int HASH_BYTES = 32;

    /** ITERATIONS。 */
    private static final int ITERATIONS = 3;

    /** MEMORY_KB。 */
    private static final int MEMORY_KB = 16384;

    /** PARALLELISM。 */
    private static final int PARALLELISM = 1;

    /** ENCODED_PARTS。 */
    private static final int ENCODED_PARTS = 5;

    /** SALT_INDEX。 */
    private static final int SALT_INDEX = 3;

    /** HASH_INDEX。 */
    private static final int HASH_INDEX = 4;

    /** 盐值随机源。 */
    private final SecureRandom random = new SecureRandom();

    /**
     * 计算密码哈希。
     *
     * @param password 明文密码
     * @return 编码后的哈希
     */
    public String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = argon2(password, salt);
        return ALGO
                + "$"
                + ITERATIONS
                + "$"
                + MEMORY_KB
                + "$"
                + Base64.getEncoder().encodeToString(salt)
                + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    /**
     * 校验明文是否匹配已存哈希。
     *
     * @param password 明文密码
     * @param encoded 已存哈希
     * @return 匹配时返回 true
     */
    public boolean matches(String password, String encoded) {
        if (password == null || encoded == null) {
            return false;
        }
        String[] parts = encoded.split("\\$");
        if (parts.length != ENCODED_PARTS || !ALGO.equals(parts[0])) {
            return false;
        }
        byte[] salt = Base64.getDecoder().decode(parts[SALT_INDEX]);
        byte[] expected = Base64.getDecoder().decode(parts[HASH_INDEX]);
        byte[] actual = argon2(password, salt);
        return MessageDigest.isEqual(expected, actual);
    }

    /**
     * 判断编码值是否为慢哈希。
     *
     * @param encoded 已存哈希
     * @return 是慢哈希时返回 true
     */
    public boolean isSlowHash(String encoded) {
        return encoded != null && encoded.startsWith(ALGO + "$");
    }

    private static byte[] argon2(String password, byte[] salt) {
        Argon2Parameters parameters = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withIterations(ITERATIONS)
                .withMemoryAsKB(MEMORY_KB)
                .withParallelism(PARALLELISM)
                .withSalt(salt)
                .build();
        Argon2BytesGenerator generator = new Argon2BytesGenerator();
        generator.init(parameters);
        byte[] hash = new byte[HASH_BYTES];
        generator.generateBytes(password.getBytes(StandardCharsets.UTF_8), hash);
        return hash;
    }
}
