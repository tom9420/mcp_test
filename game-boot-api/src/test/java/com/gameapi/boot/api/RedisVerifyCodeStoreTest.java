package com.gameapi.boot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gameapi.user.enums.VerifyCodeChannel;
import com.gameapi.user.model.dto.VerifyCodeRecordDTO;
import com.gameapi.user.model.dto.VerifyTokenRecordDTO;
import com.gameapi.user.redis.RedisOauthAuthCodeAccess;
import com.gameapi.user.redis.RedisVerifyCodeAccess;
import com.gameapi.user.redis.RedisVerifyCodeCountAccess;
import com.gameapi.user.redis.RedisVerifyCodeCurrentAccess;
import com.gameapi.user.service.VerifyCodeKeys;
import com.gameapi.user.service.VerifyCodeWindows;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

/** 真实 Redis 上的验证码热路径行为。 */
class RedisVerifyCodeStoreTest {

    private static final String REDIS_IMAGE = "redis:7.4.12";

    private static final int REDIS_PORT = 6379;

    private static final int CODE_TTL = 2;

    private static final int TOKEN_TTL = 30;

    private static final int COOLDOWN_TTL = 2;

    private static final int FAIL_LIMIT = 5;

    private static final int CONCURRENT_THREADS = 8;

    private static final int AWAIT_SECONDS = 10;

    private static final int OAUTH_CODE_TTL = 600;

    private static GenericContainer<?> redisContainer;

    private static LettuceConnectionFactory connectionFactory;

    private static StringRedisTemplate redis;

    private RedisVerifyCodeAccess store;

    private RedisVerifyCodeCurrentAccess currentStore;

    private RedisVerifyCodeCountAccess countStore;

    @BeforeAll
    static void startRedis() {
        redisContainer = new GenericContainer<>(DockerImageName.parse(REDIS_IMAGE)).withExposedPorts(REDIS_PORT);
        redisContainer.start();
        RedisStandaloneConfiguration standalone =
                new RedisStandaloneConfiguration(redisContainer.getHost(), redisContainer.getMappedPort(REDIS_PORT));
        connectionFactory = new LettuceConnectionFactory(standalone);
        connectionFactory.afterPropertiesSet();
        redis = new StringRedisTemplate(connectionFactory);
        redis.afterPropertiesSet();
    }

    @AfterAll
    static void stopRedis() {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
        if (redisContainer != null) {
            redisContainer.stop();
        }
    }

    @BeforeEach
    void reset() {
        redis.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });
        store = new RedisVerifyCodeAccess(redis);
        currentStore = new RedisVerifyCodeCurrentAccess(redis);
        countStore = new RedisVerifyCodeCountAccess(redis);
        store.ping();
    }

    @Test
    void oauthAuthCodeAndStateConsumeOnceWithTtl() {
        RedisOauthAuthCodeAccess oauthStore = new RedisOauthAuthCodeAccess(redis);
        oauthStore.ping();
        assertTrue(oauthStore.consumeOnce("code-hash-1", "state-hash-1"));
        assertFalse(oauthStore.consumeOnce("code-hash-1", "state-hash-1"));
        Long ttl = redis.getExpire("game:auth:oauth:code:code-hash-1");
        assertNotNull(ttl);
        assertTrue(ttl > 0 && ttl <= OAUTH_CODE_TTL);
    }

    @Test
    void issuedCodeHasTtlAndStoresHashOnly() {
        VerifyCodeRecordDTO record = record("req-1", "hash-1", "1:2025550101");
        store.saveIssuedCode(record, VerifyCodeChannel.SMS, CODE_TTL, COOLDOWN_TTL);
        String currentKey = VerifyCodeKeys.current(VerifyCodeChannel.SMS, record.getTargetKey());
        Long ttl = redis.getExpire(currentKey);
        assertNotNull(ttl);
        assertTrue(ttl > 0 && ttl <= CODE_TTL);
        assertEquals("hash-1", redis.opsForHash().get(currentKey, "codeHash"));
        assertFalse(String.valueOf(redis.opsForHash().values(currentKey)).contains("123456"));
        assertTrue(store.coolingDown(VerifyCodeChannel.SMS, record.getTargetKey()));
    }

    @Test
    void overwriteRemovesPreviousRequest() {
        store.saveIssuedCode(record("req-old", "hash-old", "1:2025550101"), VerifyCodeChannel.SMS, 30, 1);
        store.saveIssuedCode(record("req-new", "hash-new", "1:2025550101"), VerifyCodeChannel.SMS, 30, 1);
        assertNull(store.findByRequestId("req-old"));
        assertEquals("req-new", store.findByRequestId("req-new").getCodeRequestId());
        assertEquals(
                "req-new",
                currentStore.findCurrent(VerifyCodeChannel.SMS, "1:2025550101").getCodeRequestId());
        assertTrue(store.consumeCode(
                currentStore.findCurrent(VerifyCodeChannel.SMS, "1:2025550101"), VerifyCodeChannel.SMS));
        assertNull(currentStore.findCurrent(VerifyCodeChannel.SMS, "1:2025550101"));
    }

    @Test
    void failCountInvalidatesAtLimit() {
        VerifyCodeRecordDTO record = record("req-fail", "hash-fail", "user@example.com");
        store.saveIssuedCode(record, VerifyCodeChannel.EMAIL, 30, 1);
        for (int i = 1; i < FAIL_LIMIT; i++) {
            assertEquals(i, store.incrementFail(record, VerifyCodeChannel.EMAIL, FAIL_LIMIT));
        }
        assertEquals(FAIL_LIMIT, store.incrementFail(record, VerifyCodeChannel.EMAIL, FAIL_LIMIT));
        assertNull(store.findByRequestId("req-fail"));
    }

    @Test
    void countersExpireWithWindowTtl() {
        Instant now = Instant.parse("2026-12-23T10:15:00Z");
        String key = VerifyCodeKeys.accountDay(VerifyCodeChannel.SMS, "1:2025550101", now);
        int ttl = VerifyCodeWindows.dayTtlSeconds(now);
        assertEquals(1, countStore.incrementCount(key, ttl));
        Long expire = redis.getExpire(key);
        assertNotNull(expire);
        assertTrue(expire > 0 && expire <= ttl);
        assertEquals(ttl, 49500);
    }

    @Test
    void lockIsExclusiveAndReleasedByOwner() {
        assertTrue(store.tryLock(VerifyCodeChannel.SMS, "1:2025550101", "owner-a", 5));
        assertFalse(store.tryLock(VerifyCodeChannel.SMS, "1:2025550101", "owner-b", 5));
        store.unlock(VerifyCodeChannel.SMS, "1:2025550101", "owner-b");
        assertFalse(store.tryLock(VerifyCodeChannel.SMS, "1:2025550101", "owner-b", 5));
        store.unlock(VerifyCodeChannel.SMS, "1:2025550101", "owner-a");
        assertTrue(store.tryLock(VerifyCodeChannel.SMS, "1:2025550101", "owner-b", 5));
    }

    @Test
    void expiredOwnerCannotDeleteNewLock() throws Exception {
        assertTrue(store.tryLock(VerifyCodeChannel.SMS, "1:2025550101", "owner-a", 1));
        Thread.sleep(Duration.ofSeconds(2).toMillis());
        assertTrue(store.tryLock(VerifyCodeChannel.SMS, "1:2025550101", "owner-b", 5));
        store.unlock(VerifyCodeChannel.SMS, "1:2025550101", "owner-a");
        assertFalse(store.tryLock(VerifyCodeChannel.SMS, "1:2025550101", "owner-c", 5));
        store.unlock(VerifyCodeChannel.SMS, "1:2025550101", "owner-b");
        assertTrue(store.tryLock(VerifyCodeChannel.SMS, "1:2025550101", "owner-c", 5));
    }

    @Test
    void consumeSucceedsOnlyOnce() {
        VerifyCodeRecordDTO record = record("req-once", "hash-once", "1:2025550101");
        store.saveIssuedCode(record, VerifyCodeChannel.SMS, 30, 1);
        assertTrue(store.consumeCode(record, VerifyCodeChannel.SMS));
        assertFalse(store.consumeCode(record, VerifyCodeChannel.SMS));
        assertNull(store.findByRequestId("req-once"));
    }

    @Test
    void concurrentConsumeSucceedsOnlyOnce() throws Exception {
        VerifyCodeRecordDTO record = record("req-race", "hash-race", "1:2025550101");
        store.saveIssuedCode(record, VerifyCodeChannel.SMS, 30, 1);
        AtomicInteger successes = new AtomicInteger();
        runConcurrent(() -> {
            if (store.consumeCode(record, VerifyCodeChannel.SMS)) {
                successes.incrementAndGet();
            }
        });
        assertEquals(1, successes.get());
        assertNull(store.findByRequestId("req-race"));
    }

    @Test
    void tryIncrementStopsAtLimit() {
        String key = VerifyCodeKeys.accountHour(
                VerifyCodeChannel.SMS, "1:2025550101", Instant.parse("2026-12-23T10:15:00Z"));
        assertTrue(countStore.tryIncrement(key, 30, 1));
        assertFalse(countStore.tryIncrement(key, 30, 1));
        countStore.decrement(key);
        assertEquals(0, countStore.readCount(key));
    }

    @Test
    void concurrentTryIncrementDoesNotPierceLimit() throws Exception {
        String key = VerifyCodeKeys.accountHour(
                VerifyCodeChannel.SMS, "1:2025550198", Instant.parse("2026-12-23T10:15:00Z"));
        AtomicInteger successes = new AtomicInteger();
        runConcurrent(() -> {
            if (countStore.tryIncrement(key, 30, 1)) {
                successes.incrementAndGet();
            }
        });
        assertEquals(1, successes.get());
        assertEquals(1, countStore.readCount(key));
    }

    @Test
    void consumeVerifyTokenSucceedsOnlyOnce() {
        store.saveVerifyToken(
                "token-once",
                VerifyTokenRecordDTO.builder()
                        .scene("PHONE_REGISTER")
                        .targetKey("1:2025550101")
                        .used(false)
                        .build(),
                TOKEN_TTL);
        assertTrue(store.consumeVerifyToken("token-once", "PHONE_REGISTER", "1:2025550101"));
        assertFalse(store.consumeVerifyToken("token-once", "PHONE_REGISTER", "1:2025550101"));
    }

    @Test
    void consumeLoginVerifyTokenSucceedsOnlyOnce() {
        store.saveVerifyToken(
                "token-login",
                VerifyTokenRecordDTO.builder()
                        .scene("PHONE_LOGIN")
                        .targetKey("1:2025550101")
                        .used(false)
                        .build(),
                TOKEN_TTL);
        assertTrue(store.consumeVerifyToken("token-login", "PHONE_LOGIN", "1:2025550101"));
        assertFalse(store.consumeVerifyToken("token-login", "PHONE_LOGIN", "1:2025550101"));
        assertFalse(store.consumeVerifyToken("token-login", "EMAIL_LOGIN", "1:2025550101"));
    }

    @Test
    void consumePasswordVerifyTokenSucceedsOnlyOnce() {
        store.saveVerifyToken(
                "token-password-reset",
                VerifyTokenRecordDTO.builder()
                        .scene("EMAIL_PASSWORD_RESET")
                        .targetKey("reset@example.com")
                        .used(false)
                        .build(),
                TOKEN_TTL);
        assertTrue(store.consumeVerifyToken("token-password-reset", "EMAIL_PASSWORD_RESET", "reset@example.com"));
        assertFalse(store.consumeVerifyToken("token-password-reset", "EMAIL_PASSWORD_RESET", "reset@example.com"));
        store.saveVerifyToken(
                "token-password-set",
                VerifyTokenRecordDTO.builder()
                        .scene("EMAIL_PASSWORD_SET")
                        .targetKey("set@example.com")
                        .used(false)
                        .build(),
                TOKEN_TTL);
        assertFalse(store.consumeVerifyToken("token-password-set", "EMAIL_PASSWORD_RESET", "set@example.com"));
        assertTrue(store.consumeVerifyToken("token-password-set", "EMAIL_PASSWORD_SET", "set@example.com"));
        assertFalse(store.consumeVerifyToken("token-password-set", "EMAIL_PASSWORD_SET", "set@example.com"));
    }

    @Test
    void consumeCurrentPasswordSetCodeSucceedsOnlyOnce() {
        VerifyCodeRecordDTO record = VerifyCodeRecordDTO.builder()
                .codeRequestId("req-password-set")
                .codeHash("hash-password-set")
                .failCount(0)
                .scene("EMAIL_PASSWORD_SET")
                .targetKey("set@example.com")
                .build();
        store.saveIssuedCode(record, VerifyCodeChannel.EMAIL, 30, 1);
        VerifyCodeRecordDTO current = currentStore.findCurrent(VerifyCodeChannel.EMAIL, "set@example.com");
        assertEquals("EMAIL_PASSWORD_SET", current.getScene());
        assertTrue(store.consumeCode(current, VerifyCodeChannel.EMAIL));
        assertNull(currentStore.findCurrent(VerifyCodeChannel.EMAIL, "set@example.com"));
        assertFalse(store.consumeCode(record, VerifyCodeChannel.EMAIL));
    }

    @Test
    void consumeVerifyTokenRejectsSceneOrTargetMismatch() {
        store.saveVerifyToken(
                "token-mismatch",
                VerifyTokenRecordDTO.builder()
                        .scene("PHONE_REGISTER")
                        .targetKey("1:2025550101")
                        .used(false)
                        .build(),
                TOKEN_TTL);
        assertFalse(store.consumeVerifyToken("token-mismatch", "EMAIL_REGISTER", "1:2025550101"));
        assertFalse(store.consumeVerifyToken("token-mismatch", "PHONE_REGISTER", "1:2025550199"));
        assertTrue(store.consumeVerifyToken("token-mismatch", "PHONE_REGISTER", "1:2025550101"));
    }

    @Test
    void concurrentConsumeVerifyTokenSucceedsOnlyOnce() throws Exception {
        store.saveVerifyToken(
                "token-race",
                VerifyTokenRecordDTO.builder()
                        .scene("EMAIL_REGISTER")
                        .targetKey("user@example.com")
                        .used(false)
                        .build(),
                TOKEN_TTL);
        AtomicInteger successes = new AtomicInteger();
        runConcurrent(() -> {
            if (store.consumeVerifyToken("token-race", "EMAIL_REGISTER", "user@example.com")) {
                successes.incrementAndGet();
            }
        });
        assertEquals(1, successes.get());
    }

    @Test
    void expiredVerifyTokenCannotBeConsumed() throws Exception {
        store.saveVerifyToken(
                "token-expired",
                VerifyTokenRecordDTO.builder()
                        .scene("PHONE_REGISTER")
                        .targetKey("1:2025550101")
                        .used(false)
                        .build(),
                1);
        Thread.sleep(Duration.ofSeconds(2).toMillis());
        assertFalse(store.consumeVerifyToken("token-expired", "PHONE_REGISTER", "1:2025550101"));
    }

    @Test
    void phoneBindVerifyTokenConsumedOnce() {
        store.saveVerifyToken(
                "token-bind",
                VerifyTokenRecordDTO.builder()
                        .scene("PHONE_BIND")
                        .targetKey("1:2025550177")
                        .used(false)
                        .build(),
                TOKEN_TTL);
        assertTrue(store.consumeVerifyToken("token-bind", "PHONE_BIND", "1:2025550177"));
        assertFalse(store.consumeVerifyToken("token-bind", "PHONE_BIND", "1:2025550177"));
        assertFalse(store.consumeVerifyToken("token-bind", "PHONE_LOGIN", "1:2025550177"));
    }

    @Test
    void verifyTokenHasTtl() {
        store.saveVerifyToken(
                "token-hash",
                VerifyTokenRecordDTO.builder()
                        .scene("PHONE_REGISTER")
                        .targetKey("1:2025550101")
                        .used(false)
                        .build(),
                CODE_TTL);
        Long ttl = redis.getExpire(VerifyCodeKeys.verifyToken("token-hash"));
        assertNotNull(ttl);
        assertTrue(ttl > 0 && ttl <= CODE_TTL);
        assertEquals("false", redis.opsForHash().get(VerifyCodeKeys.verifyToken("token-hash"), "used"));
    }

    @Test
    void expiredCodeDisappears() throws Exception {
        store.saveIssuedCode(record("req-ttl", "hash-ttl", "1:2025550199"), VerifyCodeChannel.SMS, 1, 1);
        Thread.sleep(Duration.ofSeconds(2).toMillis());
        assertNull(store.findByRequestId("req-ttl"));
    }

    @Test
    void pingFailsWhenRedisStops() {
        GenericContainer<?> isolated =
                new GenericContainer<>(DockerImageName.parse(REDIS_IMAGE)).withExposedPorts(REDIS_PORT);
        isolated.start();
        LettuceConnectionFactory factory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration(isolated.getHost(), isolated.getMappedPort(REDIS_PORT)));
        factory.afterPropertiesSet();
        StringRedisTemplate template = new StringRedisTemplate(factory);
        template.afterPropertiesSet();
        RedisVerifyCodeAccess isolatedStore = new RedisVerifyCodeAccess(template);
        isolatedStore.ping();
        isolated.stop();
        factory.destroy();
        assertThrows(RuntimeException.class, isolatedStore::ping);
    }

    private static void runConcurrent(Runnable action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_THREADS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < CONCURRENT_THREADS; i++) {
                futures.add(pool.submit(() -> {
                    try {
                        start.await(AWAIT_SECONDS, TimeUnit.SECONDS);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("concurrent start interrupted", ex);
                    }
                    action.run();
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(AWAIT_SECONDS, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static VerifyCodeRecordDTO record(String requestId, String hash, String target) {
        return VerifyCodeRecordDTO.builder()
                .codeRequestId(requestId)
                .codeHash(hash)
                .failCount(0)
                .scene("PHONE_REGISTER")
                .targetKey(target)
                .build();
    }
}
